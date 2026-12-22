package ma.upf.info5.medbook.service;

import ma.upf.info5.medbook.config.HorairesProperties;
import ma.upf.info5.medbook.exception.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Regles sur les creneaux : horaires d'ouverture, pas de 15 minutes, chevauchement.
 * Classe sans acces base de donnees pour pouvoir la tester facilement.
 */
@Component
public class CreneauPolicy {

    static final int PAS_MINUTES = 15;

    private final HorairesProperties horaires;

    public CreneauPolicy(HorairesProperties horaires) {
        this.horaires = horaires;
    }

    public void verifierHoraires(LocalDateTime debut, int dureeMinutes) {
        if (horaires.joursFermes().contains(debut.getDayOfWeek())) {
            throw new BusinessRuleException("Le cabinet est ferme le " + debut.getDayOfWeek());
        }
        if (debut.getMinute() % PAS_MINUTES != 0 || debut.getSecond() != 0 || debut.getNano() != 0) {
            throw new BusinessRuleException("Un rendez-vous commence sur un multiple de 15 minutes (ex : 09:00, 09:15)");
        }
        if (dureeMinutes % PAS_MINUTES != 0) {
            throw new BusinessRuleException("La duree doit etre un multiple de 15 minutes");
        }
        LocalTime heureDebut = debut.toLocalTime();
        LocalDateTime fin = debut.plusMinutes(dureeMinutes);
        boolean finLeMemeJour = fin.toLocalDate().equals(debut.toLocalDate());
        if (heureDebut.isBefore(horaires.ouverture()) || !finLeMemeJour
                || fin.toLocalTime().isAfter(horaires.fermeture())) {
            throw new BusinessRuleException("Hors horaires d'ouverture (" + horaires.ouverture() + " - "
                    + horaires.fermeture() + ")");
        }
    }

    public void verifierPasDansLePasse(LocalDateTime debut, LocalDateTime maintenant) {
        if (!debut.isAfter(maintenant)) {
            throw new BusinessRuleException("Impossible de reserver un creneau passe");
        }
    }

    /** Deux intervalles [debut, fin[ se chevauchent si chacun commence avant la fin de l'autre. */
    public static boolean chevauche(LocalDateTime debutA, LocalDateTime finA, LocalDateTime debutB, LocalDateTime finB) {
        return debutA.isBefore(finB) && debutB.isBefore(finA);
    }
}
