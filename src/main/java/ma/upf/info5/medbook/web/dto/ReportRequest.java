package ma.upf.info5.medbook.web.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record ReportRequest(@NotNull @Future LocalDateTime nouvelleDateHeure) {
}
