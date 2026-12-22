package ma.upf.info5.medbook.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

/**
 * Horaires d'ouverture du cabinet (application.yml : medbook.horaires.*).
 */
@ConfigurationProperties(prefix = "medbook.horaires")
public record HorairesProperties(@DateTimeFormat(pattern = "HH:mm") LocalTime ouverture,
                                 @DateTimeFormat(pattern = "HH:mm") LocalTime fermeture,
                                 Set<DayOfWeek> joursFermes) {

    public HorairesProperties {
        if (ouverture == null) {
            ouverture = LocalTime.of(8, 0);
        }
        if (fermeture == null) {
            fermeture = LocalTime.of(18, 0);
        }
        if (joursFermes == null) {
            joursFermes = Set.of(DayOfWeek.SUNDAY);
        }
    }
}
