package ma.upf.info5.medbook.web.dto;

import ma.upf.info5.medbook.domain.RendezVous;
import ma.upf.info5.medbook.domain.StatutRendezVous;

import java.time.LocalDateTime;

public record RendezVousResponse(Long id, Long medecinId, String medecin, String specialite, Long patientId,
                                 String patient, LocalDateTime dateHeure, LocalDateTime fin, int dureeMinutes,
                                 String motif, StatutRendezVous statut, String motifAnnulation) {

    public static RendezVousResponse of(RendezVous r) {
        var m = r.getMedecin();
        var p = r.getPatient();
        return new RendezVousResponse(r.getId(), m.getId(), "Dr " + m.getPrenom() + " " + m.getNom(),
                m.getSpecialite().getCode(), p.getId(), p.getPrenom() + " " + p.getNom(), r.getDateHeure(),
                r.getFin(), r.getDureeMinutes(), r.getMotif(), r.getStatut(), r.getMotifAnnulation());
    }
}
