package ma.upf.info5.medbook.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SpecialiteRequest(
        @NotBlank @Pattern(regexp = "^[A-Za-z]{2,10}$", message = "le code contient 2 a 10 lettres") String code,
        @NotBlank @Size(max = 80) String libelle) {
}
