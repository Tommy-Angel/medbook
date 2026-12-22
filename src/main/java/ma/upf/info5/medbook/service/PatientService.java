package ma.upf.info5.medbook.service;

import ma.upf.info5.medbook.domain.Patient;
import ma.upf.info5.medbook.domain.StatutRendezVous;
import ma.upf.info5.medbook.exception.ConflictException;
import ma.upf.info5.medbook.exception.ResourceNotFoundException;
import ma.upf.info5.medbook.repository.PatientRepository;
import ma.upf.info5.medbook.repository.RendezVousRepository;
import ma.upf.info5.medbook.web.dto.PatientRequest;
import ma.upf.info5.medbook.web.dto.PatientResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class PatientService {

    private final PatientRepository patients;
    private final RendezVousRepository rendezVous;

    public PatientService(PatientRepository patients, RendezVousRepository rendezVous) {
        this.patients = patients;
        this.rendezVous = rendezVous;
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> rechercher(String q) {
        String filtre = q == null || q.isBlank() ? null : q.trim();
        return patients.rechercher(filtre).stream().map(PatientResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public PatientResponse trouver(Long id) {
        return PatientResponse.of(charger(id));
    }

    public PatientResponse creer(PatientRequest req) {
        if (patients.existsByCinIgnoreCase(req.cin())) {
            throw new ConflictException("Un patient existe deja avec la CIN " + req.cin());
        }
        if (patients.existsByEmailIgnoreCase(req.email())) {
            throw new ConflictException("Email deja utilise : " + req.email());
        }
        Patient p = new Patient(req.nom(), req.prenom(), req.cin().toUpperCase(), req.email().toLowerCase(),
                req.telephone(), req.dateNaissance());
        return PatientResponse.of(patients.save(p));
    }

    public PatientResponse modifier(Long id, PatientRequest req) {
        Patient p = charger(id);
        if (patients.existsByCinIgnoreCaseAndIdNot(req.cin(), id)) {
            throw new ConflictException("Un patient existe deja avec la CIN " + req.cin());
        }
        if (patients.existsByEmailIgnoreCaseAndIdNot(req.email(), id)) {
            throw new ConflictException("Email deja utilise : " + req.email());
        }
        p.setNom(req.nom());
        p.setPrenom(req.prenom());
        p.setCin(req.cin().toUpperCase());
        p.setEmail(req.email().toLowerCase());
        p.setTelephone(req.telephone());
        p.setDateNaissance(req.dateNaissance());
        return PatientResponse.of(p);
    }

    public void supprimer(Long id) {
        Patient p = charger(id);
        if (rendezVous.existsByPatientIdAndStatut(id, StatutRendezVous.PLANIFIE)) {
            throw new ConflictException("Le patient a des rendez-vous planifies, annulez-les d'abord");
        }
        if (rendezVous.existsByPatientId(id)) {
            throw new ConflictException("Le patient a un historique de rendez-vous, suppression impossible");
        }
        patients.delete(p);
    }

    Patient charger(Long id) {
        return patients.findById(id).orElseThrow(() -> new ResourceNotFoundException("Patient", id));
    }
}
