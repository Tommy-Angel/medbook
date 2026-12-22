package ma.upf.info5.medbook.web.dto;

import ma.upf.info5.medbook.domain.Specialite;

public record SpecialiteResponse(Long id, String code, String libelle) {

    public static SpecialiteResponse of(Specialite s) {
        return new SpecialiteResponse(s.getId(), s.getCode(), s.getLibelle());
    }
}
