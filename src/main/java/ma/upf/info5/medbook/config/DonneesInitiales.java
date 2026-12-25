package ma.upf.info5.medbook.config;

import ma.upf.info5.medbook.domain.Specialite;
import ma.upf.info5.medbook.repository.SpecialiteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/** Insere quelques specialites au premier demarrage (base vide). */
@Component
@Order(1)
@Profile("!test")
public class DonneesInitiales implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DonneesInitiales.class);

    private final SpecialiteRepository specialites;

    public DonneesInitiales(SpecialiteRepository specialites) {
        this.specialites = specialites;
    }

    @Override
    public void run(String... args) {
        if (specialites.count() > 0) {
            return;
        }
        specialites.saveAll(List.of(
                new Specialite("GEN", "Medecine generale"),
                new Specialite("CARDIO", "Cardiologie"),
                new Specialite("DERMA", "Dermatologie"),
                new Specialite("PEDIA", "Pediatrie"),
                new Specialite("OPHTA", "Ophtalmologie")));
        LOG.info("Specialites initiales inserees");
    }
}
