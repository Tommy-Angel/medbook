package ma.upf.info5.medbook.repository;

import ma.upf.info5.medbook.PostgresContainerConfig;
import ma.upf.info5.medbook.domain.Medecin;
import ma.upf.info5.medbook.domain.Patient;
import ma.upf.info5.medbook.domain.RendezVous;
import ma.upf.info5.medbook.domain.Specialite;
import ma.upf.info5.medbook.domain.StatutRendezVous;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresContainerConfig.class)
@ActiveProfiles("test")
class RepositoryIT {

    private static final LocalDateTime LUNDI_9H = LocalDateTime.of(2030, 1, 7, 9, 0);

    @Autowired
    private SpecialiteRepository specialites;
    @Autowired
    private MedecinRepository medecins;
    @Autowired
    private PatientRepository patients;
    @Autowired
    private RendezVousRepository rendezVous;

    private Medecin cardiologue;
    private Patient patient;

    @BeforeEach
    void setUp() {
        Specialite cardio = specialites.save(new Specialite("CARDIO", "Cardiologie"));
        Specialite derma = specialites.save(new Specialite("DERMA", "Dermatologie"));
        cardiologue = medecins.save(new Medecin("Alaoui", "Karim", "k.alaoui@medbook.ma", null, cardio));
        medecins.save(new Medecin("Tazi", "Nadia", "n.tazi@medbook.ma", null, derma));
        patient = patients.save(new Patient("Bennani", "Salma", "CD123456", "salma@mail.com", null,
                LocalDate.of(1998, 4, 12)));
    }

    @Test
    void emailMedecinUniqueEnBase() {
        Specialite s = specialites.findByCodeIgnoreCase("cardio").orElseThrow();
        assertThatThrownBy(() -> medecins.saveAndFlush(new Medecin("X", "Y", "k.alaoui@medbook.ma", null, s)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rechercheMedecinAvecEtSansFiltres() {
        assertThat(medecins.rechercher(null, null)).hasSize(2);
        assertThat(medecins.rechercher("ala", null)).extracting(Medecin::getNom).containsExactly("Alaoui");
        assertThat(medecins.rechercher(null, "derma")).extracting(Medecin::getNom).containsExactly("Tazi");
        assertThat(medecins.rechercher("ala", "DERMA")).isEmpty();
    }

    @Test
    void recherchePatientParNomOuCin() {
        assertThat(patients.rechercher("benn")).hasSize(1);
        assertThat(patients.rechercher("cd123456")).hasSize(1);
        assertThat(patients.rechercher("inconnu")).isEmpty();
        assertThat(patients.rechercher(null)).hasSize(1);
    }

    @Test
    void rendezVousDuJourIgnoreLesAnnules() {
        rendezVous.save(new RendezVous(cardiologue, patient, LUNDI_9H, 30, "Controle"));
        RendezVous annule = new RendezVous(cardiologue, patient, LUNDI_9H.plusHours(2), 30, "Bilan");
        annule.setStatut(StatutRendezVous.ANNULE);
        rendezVous.save(annule);
        rendezVous.save(new RendezVous(cardiologue, patient, LUNDI_9H.plusDays(1), 30, "Autre jour"));

        var jour = LUNDI_9H.toLocalDate().atStartOfDay();
        assertThat(rendezVous.findDuMedecin(cardiologue.getId(), StatutRendezVous.PLANIFIE, jour, jour.plusDays(1)))
                .hasSize(1);
        assertThat(rendezVous.planning(cardiologue.getId(), jour, jour.plusDays(1))).hasSize(2);
    }

    @Test
    void filtresDynamiques() {
        rendezVous.save(new RendezVous(cardiologue, patient, LUNDI_9H, 30, "Controle"));

        var parSpecialite = rendezVous.findAll(
                RendezVousSpecifications.filtrer(null, null, "cardio", LUNDI_9H.toLocalDate(), null), Sort.by("dateHeure"));
        var autreJour = rendezVous.findAll(
                RendezVousSpecifications.filtrer(null, patient.getId(), null, LUNDI_9H.toLocalDate().plusDays(3), null));

        assertThat(parSpecialite).hasSize(1);
        assertThat(autreJour).isEmpty();
    }
}
