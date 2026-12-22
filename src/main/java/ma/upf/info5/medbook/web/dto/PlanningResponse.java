package ma.upf.info5.medbook.web.dto;

import java.time.LocalDate;
import java.util.List;

public record PlanningResponse(Long medecinId, String medecin, LocalDate date, int nombreRendezVous,
                               List<RendezVousResponse> rendezVous) {
}
