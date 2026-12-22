package ma.upf.info5.medbook.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(HorairesProperties.class)
public class AppConfig {

    /** Horloge injectable : les tests peuvent figer la date du jour. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public OpenAPI medbookOpenApi() {
        return new OpenAPI().info(new Info()
                .title("MedBook API")
                .version("1.0.0")
                .description("Gestion des medecins, patients et rendez-vous medicaux - Projet 5 Info5 UPF")
                .contact(new Contact().name("Equipe MedBook - Groupe 1")));
    }
}
