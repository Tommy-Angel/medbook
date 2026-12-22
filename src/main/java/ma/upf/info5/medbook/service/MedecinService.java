package ma.upf.info5.medbook.service;

import ma.upf.info5.medbook.domain.Medecin;
import ma.upf.info5.medbook.domain.Specialite;
import ma.upf.info5.medbook.exception.ConflictException;
import ma.upf.info5.medbook.exception.ResourceNotFoundException;
import ma.upf.info5.medbook.repository.MedecinRepository;
import ma.upf.info5.medbook.repository.RendezVousRepository;
import ma.upf.info5.medbook.repository.SpecialiteRepository;
import ma.upf.info5.medbook.web.dto.MedecinRequest;
import ma.upf.info5.medbook.web.dto.MedecinResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class MedecinService {

    private final MedecinRepository medecins;
    private final SpecialiteRepository specialites;
    private final RendezVousRepository rendezVous;

    public MedecinService(MedecinRepository medecins, SpecialiteRepository specialites,
                          RendezVousRepository rendezVous) {
        this.medecins = medecins;
        this.specialites = specialites;
        this.rendezVous = rendezVous;
    }

    @Transactional(readOnly = true)
    public List<MedecinResponse> rechercher(String nom, String specialite) {
        return medecins.rechercher(vide(nom), vide(specialite)).stream().map(MedecinResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public MedecinResponse trouver(Long id) {
        return MedecinResponse.of(charger(id));
    }

    public MedecinResponse creer(MedecinRequest req) {
        if (medecins.existsByEmailIgnoreCase(req.email())) {
            throw new ConflictException("Email deja utilise : " + req.email());
        }
        Medecin m = new Medecin(req.nom(), req.prenom(), req.email().toLowerCase(), req.telephone(),
                specialite(req.specialiteId()));
        return MedecinResponse.of(medecins.save(m));
    }

    public MedecinResponse modifier(Long id, MedecinRequest req) {
        Medecin m = charger(id);
        if (medecins.existsByEmailIgnoreCaseAndIdNot(req.email(), id)) {
            throw new ConflictException("Email deja utilise : " + req.email());
        }
        m.setNom(req.nom());
        m.setPrenom(req.prenom());
        m.setEmail(req.email().toLowerCase());
        m.setTelephone(req.telephone());
        m.setSpecialite(specialite(req.specialiteId()));
        return MedecinResponse.of(m);
    }

    public void supprimer(Long id) {
        Medecin m = charger(id);
        if (rendezVous.existsByMedecinId(id)) {
            throw new ConflictException("Le medecin a des rendez-vous, suppression impossible");
        }
        medecins.delete(m);
    }

    Medecin charger(Long id) {
        return medecins.findById(id).orElseThrow(() -> new ResourceNotFoundException("Medecin", id));
    }

    private Specialite specialite(Long id) {
        return specialites.findById(id).orElseThrow(() -> new ResourceNotFoundException("Specialite", id));
    }

    private static String vide(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
