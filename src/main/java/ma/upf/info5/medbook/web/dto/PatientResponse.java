package ma.upf.info5.medbook.web.dto;

import ma.upf.info5.medbook.domain.Patient;

import java.time.LocalDate;

public record PatientResponse(Long id, String nom, String prenom, String cin, String email, String telephone,
                              LocalDate dateNaissance) {

    public static PatientResponse of(Patient p) {
        return new PatientResponse(p.getId(), p.getNom(), p.getPrenom(), p.getCin(), p.getEmail(),
                p.getTelephone(), p.getDateNaissance());
    }
}
