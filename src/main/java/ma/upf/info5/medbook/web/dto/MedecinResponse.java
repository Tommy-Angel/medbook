package ma.upf.info5.medbook.web.dto;

import ma.upf.info5.medbook.domain.Medecin;

public record MedecinResponse(Long id, String nom, String prenom, String email, String telephone,
                              SpecialiteResponse specialite) {

    public static MedecinResponse of(Medecin m) {
        return new MedecinResponse(m.getId(), m.getNom(), m.getPrenom(), m.getEmail(), m.getTelephone(),
                SpecialiteResponse.of(m.getSpecialite()));
    }
}
