package ma.upf.info5.medbook.repository;

import ma.upf.info5.medbook.domain.RendezVous;
import ma.upf.info5.medbook.domain.StatutRendezVous;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Filtres dynamiques pour GET /api/rendez-vous.
 * Chaque critere null est ignore.
 */
public final class RendezVousSpecifications {

    private RendezVousSpecifications() {
    }

    public static Specification<RendezVous> filtrer(Long medecinId, Long patientId, String specialite,
                                                    LocalDate date, StatutRendezVous statut) {
        return Specification.where(medecin(medecinId))
                .and(patient(patientId))
                .and(specialite(specialite))
                .and(jour(date))
                .and(statut(statut));
    }

    static Specification<RendezVous> medecin(Long medecinId) {
        return (root, query, cb) -> medecinId == null ? null : cb.equal(root.get("medecin").get("id"), medecinId);
    }

    static Specification<RendezVous> patient(Long patientId) {
        return (root, query, cb) -> patientId == null ? null : cb.equal(root.get("patient").get("id"), patientId);
    }

    static Specification<RendezVous> specialite(String code) {
        return (root, query, cb) -> code == null || code.isBlank() ? null
                : cb.equal(cb.upper(root.get("medecin").get("specialite").<String>get("code")), code.toUpperCase());
    }

    static Specification<RendezVous> jour(LocalDate date) {
        return (root, query, cb) -> date == null ? null
                : cb.between(root.<LocalDateTime>get("dateHeure"), date.atStartOfDay(), date.atTime(23, 59, 59));
    }

    static Specification<RendezVous> statut(StatutRendezVous statut) {
        return (root, query, cb) -> statut == null ? null : cb.equal(root.get("statut"), statut);
    }
}
