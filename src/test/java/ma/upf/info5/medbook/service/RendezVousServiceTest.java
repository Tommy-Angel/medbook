package ma.upf.info5.medbook.service;

import ma.upf.info5.medbook.config.HorairesProperties;
import ma.upf.info5.medbook.domain.Medecin;
import ma.upf.info5.medbook.domain.Patient;
import ma.upf.info5.medbook.domain.RendezVous;
import ma.upf.info5.medbook.domain.StatutRendezVous;
import ma.upf.info5.medbook.exception.BusinessRuleException;
import ma.upf.info5.medbook.exception.ConflictException;
import ma.upf.info5.medbook.exception.ResourceNotFoundException;
import ma.upf.info5.medbook.repository.MedecinRepository;
import ma.upf.info5.medbook.repository.PatientRepository;
import ma.upf.info5.medbook.repository.RendezVousRepository;
import ma.upf.info5.medbook.web.dto.PlanningResponse;
import ma.upf.info5.medbook.web.dto.RendezVousRequest;
import ma.upf.info5.medbook.web.dto.RendezVousResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RendezVousServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    // "aujourd'hui" fige au lundi 4 janvier 2027 a 10h
    private static final Clock CLOCK = Clock.fixed(LocalDateTime.of(2027, 1, 4, 10, 0).atZone(ZONE).toInstant(), ZONE);
    private static final LocalDateTime LUNDI_9H = LocalDateTime.of(2027, 1, 11, 9, 0);

    @Mock
    private RendezVousRepository rendezVous;
    @Mock
    private MedecinRepository medecins;
    @Mock
    private PatientRepository patients;

    private RendezVousService service;
    private Medecin medecin;
    private Patient patient;

    @BeforeEach
    void setUp() {
        CreneauPolicy policy = new CreneauPolicy(new HorairesProperties(null, null, null));
        service = new RendezVousService(rendezVous, medecins, patients, policy, CLOCK);
        medecin = Fixtures.medecin(1L);
        patient = Fixtures.patient(2L);
    }

    private void medecinEtPatientExistent() {
        when(medecins.findById(1L)).thenReturn(Optional.of(medecin));
        when(patients.findById(2L)).thenReturn(Optional.of(patient));
    }

    private void agendaMedecin(RendezVous... existants) {
        when(rendezVous.findDuMedecin(eq(1L), eq(StatutRendezVous.PLANIFIE), any(), any())).thenReturn(List.of(existants));
    }

    private void agendaPatient(RendezVous... existants) {
        when(rendezVous.findDuPatient(eq(2L), eq(StatutRendezVous.PLANIFIE), any(), any())).thenReturn(List.of(existants));
    }

    @Nested
    class Reservation {

        @Test
        void reserveUnCreneauLibre() {
            medecinEtPatientExistent();
            agendaMedecin();
            agendaPatient();
            when(rendezVous.save(any(RendezVous.class))).thenAnswer(inv -> {
                RendezVous r = inv.getArgument(0);
                r.setId(10L);
                return r;
            });

            RendezVousResponse res = service.reserver(new RendezVousRequest(1L, 2L, LUNDI_9H, 30, "Controle"));

            assertThat(res.id()).isEqualTo(10L);
            assertThat(res.statut()).isEqualTo(StatutRendezVous.PLANIFIE);
            assertThat(res.fin()).isEqualTo(LUNDI_9H.plusMinutes(30));
            assertThat(res.specialite()).isEqualTo("CARDIO");
        }

        @Test
        void refuseLaDoubleReservationDuMedecin() {
            medecinEtPatientExistent();
            Patient autre = Fixtures.patient(3L);
            agendaMedecin(Fixtures.rdv(5L, medecin, autre, LUNDI_9H.plusMinutes(15), 30));

            assertThatThrownBy(() -> service.reserver(new RendezVousRequest(1L, 2L, LUNDI_9H, 30, null)))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("medecin")
                    .hasMessageContaining("09:15");
            verify(rendezVous, never()).save(any());
        }

        @Test
        void refuseSiLePatientEstDejaPrisAilleurs() {
            medecinEtPatientExistent();
            agendaMedecin();
            Medecin autreMedecin = Fixtures.medecin(7L);
            agendaPatient(Fixtures.rdv(6L, autreMedecin, patient, LUNDI_9H, 60));

            assertThatThrownBy(() -> service.reserver(new RendezVousRequest(1L, 2L, LUNDI_9H.plusMinutes(30), 30, null)))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("patient");
        }

        @Test
        void accepteUnCreneauColleAuPrecedent() {
            medecinEtPatientExistent();
            agendaMedecin(Fixtures.rdv(5L, medecin, Fixtures.patient(3L), LUNDI_9H, 30));
            agendaPatient();
            when(rendezVous.save(any(RendezVous.class))).thenAnswer(inv -> inv.getArgument(0));

            RendezVousResponse res = service.reserver(new RendezVousRequest(1L, 2L, LUNDI_9H.plusMinutes(30), 30, null));

            assertThat(res.dateHeure()).isEqualTo(LUNDI_9H.plusMinutes(30));
        }

        @Test
        void refuseHorsHoraires() {
            medecinEtPatientExistent();
            assertThatThrownBy(() -> service.reserver(new RendezVousRequest(1L, 2L, LUNDI_9H.withHour(19), 30, null)))
                    .isInstanceOf(BusinessRuleException.class);
        }

        @Test
        void refuseUnCreneauPasse() {
            medecinEtPatientExistent();
            LocalDateTime hier = LocalDateTime.of(2027, 1, 1, 9, 0);
            assertThatThrownBy(() -> service.reserver(new RendezVousRequest(1L, 2L, hier, 30, null)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("passe");
        }

        @Test
        void medecinInconnu() {
            when(medecins.findById(1L)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.reserver(new RendezVousRequest(1L, 2L, LUNDI_9H, 30, null)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Medecin");
        }

        @Test
        void patientInconnu() {
            when(medecins.findById(1L)).thenReturn(Optional.of(medecin));
            when(patients.findById(2L)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.reserver(new RendezVousRequest(1L, 2L, LUNDI_9H, 30, null)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Patient");
        }
    }

    @Nested
    class CycleDeVie {

        private RendezVous existant;

        @BeforeEach
        void rdvExistant() {
            existant = Fixtures.rdv(5L, medecin, patient, LUNDI_9H, 30);
            when(rendezVous.findById(5L)).thenReturn(Optional.of(existant));
        }

        @Test
        void reporterIgnoreLeRendezVousLuiMeme() {
            // le rdv deplace de 15 min chevauche son ancien creneau : ce n'est pas un conflit
            agendaMedecin(existant);
            agendaPatient(existant);

            RendezVousResponse res = service.reporter(5L, LUNDI_9H.plusMinutes(15));

            assertThat(res.dateHeure()).isEqualTo(LUNDI_9H.plusMinutes(15));
        }

        @Test
        void reporterSurUnCreneauOccupe() {
            agendaMedecin(existant, Fixtures.rdv(8L, medecin, Fixtures.patient(3L), LUNDI_9H.withHour(11), 30));

            assertThatThrownBy(() -> service.reporter(5L, LUNDI_9H.withHour(11)))
                    .isInstanceOf(ConflictException.class);
            assertThat(existant.getDateHeure()).isEqualTo(LUNDI_9H);
        }

        @Test
        void annulerAvecMotif() {
            RendezVousResponse res = service.annuler(5L, "Patient malade");

            assertThat(res.statut()).isEqualTo(StatutRendezVous.ANNULE);
            assertThat(res.motifAnnulation()).isEqualTo("Patient malade");
        }

        @Test
        void unRendezVousAnnuleNePeutPlusEtreReporte() {
            existant.setStatut(StatutRendezVous.ANNULE);

            assertThatThrownBy(() -> service.reporter(5L, LUNDI_9H.withHour(14)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("ANNULE");
            assertThatThrownBy(() -> service.annuler(5L, "doublon"))
                    .isInstanceOf(BusinessRuleException.class);
        }

        @Test
        void terminerUnRendezVousFuturEstInterdit() {
            assertThatThrownBy(() -> service.terminer(5L))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("futur");
        }

        @Test
        void terminerUnRendezVousPasse() {
            existant.setDateHeure(LocalDateTime.of(2027, 1, 4, 9, 0));

            assertThat(service.terminer(5L).statut()).isEqualTo(StatutRendezVous.TERMINE);
        }

        @Test
        void trouverEtSupprimer() {
            assertThat(service.trouver(5L).patient()).isEqualTo("Salma Bennani");
            service.supprimer(5L);
            verify(rendezVous).delete(existant);
        }
    }

    @Test
    void rendezVousInconnu() {
        when(rendezVous.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.trouver(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void planningJournalier() {
        when(medecins.findById(1L)).thenReturn(Optional.of(medecin));
        LocalDate jour = LUNDI_9H.toLocalDate();
        when(rendezVous.planning(1L, jour.atStartOfDay(), jour.plusDays(1).atStartOfDay())).thenReturn(List.of(
                Fixtures.rdv(1L, medecin, patient, LUNDI_9H, 30),
                Fixtures.rdv(2L, medecin, Fixtures.patient(3L), LUNDI_9H.plusHours(1), 30)));

        PlanningResponse planning = service.planning(1L, jour);

        assertThat(planning.nombreRendezVous()).isEqualTo(2);
        assertThat(planning.medecin()).isEqualTo("Dr Karim Alaoui");
        assertThat(planning.rendezVous()).extracting(RendezVousResponse::id).containsExactly(1L, 2L);
    }

    @Test
    void planningMedecinInconnu() {
        when(medecins.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.planning(1L, LocalDate.now(CLOCK)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void rechercheMulticritere() {
        when(rendezVous.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(Fixtures.rdv(1L, medecin, patient, LUNDI_9H, 30)));

        List<RendezVousResponse> res = service.rechercher(1L, null, "cardio", LUNDI_9H.toLocalDate(),
                StatutRendezVous.PLANIFIE);

        assertThat(res).hasSize(1);
    }
}
