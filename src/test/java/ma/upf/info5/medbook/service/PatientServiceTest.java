package ma.upf.info5.medbook.service;

import ma.upf.info5.medbook.domain.Patient;
import ma.upf.info5.medbook.domain.StatutRendezVous;
import ma.upf.info5.medbook.exception.ConflictException;
import ma.upf.info5.medbook.exception.ResourceNotFoundException;
import ma.upf.info5.medbook.repository.PatientRepository;
import ma.upf.info5.medbook.repository.RendezVousRepository;
import ma.upf.info5.medbook.web.dto.PatientRequest;
import ma.upf.info5.medbook.web.dto.PatientResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patients;
    @Mock
    private RendezVousRepository rendezVous;
    @InjectMocks
    private PatientService service;

    private final PatientRequest requete = new PatientRequest("Bennani", "Salma", "cd123456", "Salma@Mail.com",
            "0698765432", LocalDate.of(1998, 4, 12));

    @Test
    void creerMetLaCinEnMajuscules() {
        when(patients.save(any(Patient.class))).thenAnswer(inv -> inv.getArgument(0));

        PatientResponse res = service.creer(requete);

        assertThat(res.cin()).isEqualTo("CD123456");
        assertThat(res.email()).isEqualTo("salma@mail.com");
    }

    @Test
    void cinUnique() {
        when(patients.existsByCinIgnoreCase("cd123456")).thenReturn(true);
        assertThatThrownBy(() -> service.creer(requete)).isInstanceOf(ConflictException.class).hasMessageContaining("CIN");
    }

    @Test
    void emailUnique() {
        when(patients.existsByEmailIgnoreCase("Salma@Mail.com")).thenReturn(true);
        assertThatThrownBy(() -> service.creer(requete)).isInstanceOf(ConflictException.class).hasMessageContaining("Email");
    }

    @Test
    void modifier() {
        Patient p = Fixtures.patient(2L);
        when(patients.findById(2L)).thenReturn(Optional.of(p));

        service.modifier(2L, requete);

        assertThat(p.getCin()).isEqualTo("CD123456");
        assertThat(p.getEmail()).isEqualTo("salma@mail.com");
    }

    @Test
    void modifierAvecCinDUnAutre() {
        when(patients.findById(2L)).thenReturn(Optional.of(Fixtures.patient(2L)));
        when(patients.existsByCinIgnoreCaseAndIdNot("cd123456", 2L)).thenReturn(true);
        assertThatThrownBy(() -> service.modifier(2L, requete)).isInstanceOf(ConflictException.class);
    }

    @Test
    void modifierAvecEmailDUnAutre() {
        when(patients.findById(2L)).thenReturn(Optional.of(Fixtures.patient(2L)));
        when(patients.existsByEmailIgnoreCaseAndIdNot("Salma@Mail.com", 2L)).thenReturn(true);
        assertThatThrownBy(() -> service.modifier(2L, requete)).isInstanceOf(ConflictException.class);
    }

    @Test
    void supprimerAvecRendezVousPlanifie() {
        when(patients.findById(2L)).thenReturn(Optional.of(Fixtures.patient(2L)));
        when(rendezVous.existsByPatientIdAndStatut(2L, StatutRendezVous.PLANIFIE)).thenReturn(true);
        assertThatThrownBy(() -> service.supprimer(2L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void supprimerAvecHistorique() {
        when(patients.findById(2L)).thenReturn(Optional.of(Fixtures.patient(2L)));
        when(rendezVous.existsByPatientId(2L)).thenReturn(true);
        assertThatThrownBy(() -> service.supprimer(2L)).isInstanceOf(ConflictException.class)
                .hasMessageContaining("historique");
    }

    @Test
    void supprimer() {
        Patient p = Fixtures.patient(2L);
        when(patients.findById(2L)).thenReturn(Optional.of(p));
        service.supprimer(2L);
        verify(patients).delete(p);
    }

    @Test
    void rechercher() {
        when(patients.rechercher(null)).thenReturn(List.of(Fixtures.patient(2L), Fixtures.patient(3L)));
        when(patients.rechercher("ben")).thenReturn(List.of(Fixtures.patient(2L)));
        assertThat(service.rechercher("")).hasSize(2);
        assertThat(service.rechercher(" ben ")).hasSize(1);
    }

    @Test
    void trouver() {
        when(patients.findById(2L)).thenReturn(Optional.of(Fixtures.patient(2L)));
        when(patients.findById(8L)).thenReturn(Optional.empty());
        assertThat(service.trouver(2L).nom()).isEqualTo("Bennani");
        assertThatThrownBy(() -> service.trouver(8L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
