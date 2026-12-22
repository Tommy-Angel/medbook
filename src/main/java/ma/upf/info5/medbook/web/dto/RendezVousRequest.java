package ma.upf.info5.medbook.web.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record RendezVousRequest(
        @NotNull Long medecinId,
        @NotNull Long patientId,
        @NotNull @Future LocalDateTime dateHeure,
        @NotNull @Min(15) @Max(120) Integer dureeMinutes,
        @Size(max = 255) String motif) {
}
