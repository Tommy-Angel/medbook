package ma.upf.info5.medbook.service;

import ma.upf.info5.medbook.config.HorairesProperties;
import ma.upf.info5.medbook.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreneauPolicyTest {

    // 08:00 - 18:00, ferme le dimanche (valeurs par defaut)
    private final CreneauPolicy policy = new CreneauPolicy(new HorairesProperties(null, null, null));

    private static final LocalDateTime LUNDI_9H = LocalDateTime.of(2027, 1, 11, 9, 0);

    @Test
    void creneauNormalAccepte() {
        assertThatCode(() -> policy.verifierHoraires(LUNDI_9H, 30)).doesNotThrowAnyException();
    }

    @Test
    void dimancheRefuse() {
        LocalDateTime dimanche = LocalDateTime.of(2027, 1, 10, 10, 0);
        assertThatThrownBy(() -> policy.verifierHoraires(dimanche, 30))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ferme");
    }

    @ParameterizedTest
    @CsvSource({"7, 45, 30", "17, 45, 30", "17, 30, 45", "23, 45, 30"})
    void horsHorairesRefuse(int heure, int minute, int duree) {
        LocalDateTime debut = LUNDI_9H.withHour(heure).withMinute(minute);
        assertThatThrownBy(() -> policy.verifierHoraires(debut, duree))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Hors horaires");
    }

    @Test
    void premierEtDernierCreneauAcceptes() {
        assertThatCode(() -> policy.verifierHoraires(LUNDI_9H.withHour(8), 15)).doesNotThrowAnyException();
        // se termine pile a la fermeture
        assertThatCode(() -> policy.verifierHoraires(LUNDI_9H.withHour(17).withMinute(30), 30))
                .doesNotThrowAnyException();
    }

    @Test
    void debutNonAligneSurLePasRefuse() {
        assertThatThrownBy(() -> policy.verifierHoraires(LUNDI_9H.withMinute(10), 30))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("15 minutes");
    }

    @Test
    void dureeNonMultipleDe15Refusee() {
        assertThatThrownBy(() -> policy.verifierHoraires(LUNDI_9H, 20))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("duree");
    }

    @Test
    void creneauPasseRefuse() {
        LocalDateTime maintenant = LUNDI_9H.plusHours(1);
        assertThatThrownBy(() -> policy.verifierPasDansLePasse(LUNDI_9H, maintenant))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> policy.verifierPasDansLePasse(LUNDI_9H, LUNDI_9H))
                .isInstanceOf(BusinessRuleException.class);
        assertThatCode(() -> policy.verifierPasDansLePasse(LUNDI_9H, LUNDI_9H.minusMinutes(1)))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "[{0}-{1}] vs [9:00-9:30] -> {2}")
    @CsvSource({
        "08:30, 09:00, false",   // juste avant
        "09:30, 10:00, false",   // juste apres
        "08:45, 09:15, true",    // chevauche le debut
        "09:15, 09:45, true",    // chevauche la fin
        "09:00, 09:30, true",    // identique
        "08:30, 10:00, true"     // englobe
    })
    void detectionDesChevauchements(String debut, String fin, boolean attendu) {
        LocalDateTime a = LUNDI_9H.toLocalDate().atTime(java.time.LocalTime.parse(debut));
        LocalDateTime b = LUNDI_9H.toLocalDate().atTime(java.time.LocalTime.parse(fin));
        assertThat(CreneauPolicy.chevauche(a, b, LUNDI_9H, LUNDI_9H.plusMinutes(30))).isEqualTo(attendu);
    }
}
