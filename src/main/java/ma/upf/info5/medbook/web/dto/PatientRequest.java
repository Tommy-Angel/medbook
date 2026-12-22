package ma.upf.info5.medbook.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PatientRequest(
        @NotBlank @Size(max = 60) String nom,
        @NotBlank @Size(max = 60) String prenom,
        @NotBlank @Pattern(regexp = "^[A-Za-z]{1,2}[0-9]{4,8}$", message = "CIN invalide (ex : CD123456)") String cin,
        @NotBlank @Email @Size(max = 120) String email,
        @Pattern(regexp = "^0[5-7][0-9]{8}$", message = "format attendu : 06XXXXXXXX") String telephone,
        @NotNull @Past LocalDate dateNaissance) {
}
