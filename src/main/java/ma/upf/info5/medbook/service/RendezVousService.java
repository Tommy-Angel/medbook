package ma.upf.info5.medbook.service;

import ma.upf.info5.medbook.domain.Medecin;
import ma.upf.info5.medbook.domain.Patient;
import ma.upf.info5.medbook.domain.RendezVous;
import ma.upf.info5.medbook.domain.StatutRendezVous;
import ma.upf.info5.medbook.exception.BusinessRuleException;
import ma.upf.info5.medbook.exception.ConflictException;
import ma.upf.info5.medbook.exception.ResourceNotFoundException;
import ma.upf.info5.medbook.repository.MedecinRepository;
import ma.upf.info5.medbook.repository.PatientRepository;
import ma.upf.info5.medbook.repository.RendezVousRepository;
import ma.upf.info5.medbook.repository.RendezVousSpecifications;
import ma.upf.info5.medbook.web.dto.PlanningResponse;
import ma.upf.info5.medbook.web.dto.RendezVousRequest;
import ma.upf.info5.medbook.web.dto.RendezVousResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class RendezVousService {

    private static final Logger LOG = LoggerFactory.getLogger(RendezVousService.class);
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final RendezVousRepository rendezVous;
    private final MedecinRepository medecins;
    private final PatientRepository patients;
    private final CreneauPolicy policy;
    private final Clock clock;

    public RendezVousService(RendezVousRepository rendezVous, MedecinRepository medecins, PatientRepository patients,
                             CreneauPolicy policy, Clock clock) {
        this.rendezVous = rendezVous;
        this.medecins = medecins;
        this.patients = patients;
        this.policy = policy;
        this.clock = clock;
    }

    public RendezVousResponse reserver(RendezVousRequest req) {
        Medecin medecin = medecins.findById(req.medecinId())
                .orElseThrow(() -> new ResourceNotFoundException("Medecin", req.medecinId()));
        Patient patient = patients.findById(req.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient", req.patientId()));

        verifierCreneau(medecin.getId(), patient.getId(), req.dateHeure(), req.dureeMinutes(), null);

        RendezVous rdv = new RendezVous(medecin, patient, req.dateHeure(), req.dureeMinutes(), req.motif());
        RendezVous saved = rendezVous.save(rdv);
        LOG.info("RDV {} reserve : medecin={} patient={} le {}", saved.getId(), medecin.getId(), patient.getId(),
                req.dateHeure());
        return RendezVousResponse.of(saved);
    }

    public RendezVousResponse reporter(Long id, LocalDateTime nouvelleDate) {
        RendezVous rdv = charger(id);
        exigerPlanifie(rdv, "reporte");
        verifierCreneau(rdv.getMedecin().getId(), rdv.getPatient().getId(), nouvelleDate, rdv.getDureeMinutes(), id);
        rdv.setDateHeure(nouvelleDate);
        return RendezVousResponse.of(rdv);
    }

    public RendezVousResponse annuler(Long id, String motif) {
        RendezVous rdv = charger(id);
        exigerPlanifie(rdv, "annule");
        rdv.setStatut(StatutRendezVous.ANNULE);
        rdv.setMotifAnnulation(motif);
        return RendezVousResponse.of(rdv);
    }

    public RendezVousResponse terminer(Long id) {
        RendezVous rdv = charger(id);
        exigerPlanifie(rdv, "termine");
        if (rdv.getDateHeure().isAfter(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("Un rendez-vous futur ne peut pas etre marque termine");
        }
        rdv.setStatut(StatutRendezVous.TERMINE);
        return RendezVousResponse.of(rdv);
    }

    public void supprimer(Long id) {
        rendezVous.delete(charger(id));
    }

    @Transactional(readOnly = true)
    public RendezVousResponse trouver(Long id) {
        return RendezVousResponse.of(charger(id));
    }

    @Transactional(readOnly = true)
    public List<RendezVousResponse> rechercher(Long medecinId, Long patientId, String specialite, LocalDate date,
                                               StatutRendezVous statut) {
        return rendezVous.findAll(RendezVousSpecifications.filtrer(medecinId, patientId, specialite, date, statut),
                        Sort.by("dateHeure"))
                .stream().map(RendezVousResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public PlanningResponse planning(Long medecinId, LocalDate date) {
        Medecin medecin = medecins.findById(medecinId)
                .orElseThrow(() -> new ResourceNotFoundException("Medecin", medecinId));
        List<RendezVousResponse> liste = rendezVous
                .planning(medecinId, date.atStartOfDay(), date.plusDays(1).atStartOfDay())
                .stream().map(RendezVousResponse::of).toList();
        return new PlanningResponse(medecin.getId(), "Dr " + medecin.getPrenom() + " " + medecin.getNom(), date,
                liste.size(), liste);
    }

    /**
     * Verifie horaires, date future et absence de chevauchement pour le medecin ET le patient.
     * ignorerId sert au report : le rendez-vous deplace ne doit pas entrer en conflit avec lui-meme.
     */
    private void verifierCreneau(Long medecinId, Long patientId, LocalDateTime debut, int duree, Long ignorerId) {
        policy.verifierPasDansLePasse(debut, LocalDateTime.now(clock));
        policy.verifierHoraires(debut, duree);

        LocalDateTime fin = debut.plusMinutes(duree);
        LocalDateTime jour = debut.toLocalDate().atStartOfDay();
        LocalDateTime lendemain = jour.plusDays(1);

        rendezVous.findDuMedecin(medecinId, StatutRendezVous.PLANIFIE, jour, lendemain).stream()
                .filter(r -> !Objects.equals(r.getId(), ignorerId))
                .filter(r -> CreneauPolicy.chevauche(debut, fin, r.getDateHeure(), r.getFin()))
                .findFirst()
                .ifPresent(r -> {
                    throw new ConflictException("Le medecin a deja un rendez-vous de " + r.getDateHeure().format(HEURE)
                            + " a " + r.getFin().format(HEURE));
                });

        rendezVous.findDuPatient(patientId, StatutRendezVous.PLANIFIE, jour, lendemain).stream()
                .filter(r -> !Objects.equals(r.getId(), ignorerId))
                .filter(r -> CreneauPolicy.chevauche(debut, fin, r.getDateHeure(), r.getFin()))
                .findFirst()
                .ifPresent(r -> {
                    throw new ConflictException("Le patient a deja un rendez-vous de " + r.getDateHeure().format(HEURE)
                            + " a " + r.getFin().format(HEURE));
                });
    }

    private void exigerPlanifie(RendezVous rdv, String action) {
        if (!rdv.estActif()) {
            throw new BusinessRuleException("Un rendez-vous " + rdv.getStatut() + " ne peut pas etre " + action);
        }
    }

    private RendezVous charger(Long id) {
        return rendezVous.findById(id).orElseThrow(() -> new ResourceNotFoundException("RendezVous", id));
    }
}
