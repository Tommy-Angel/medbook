package ma.upf.info5.medbook.service;

import ma.upf.info5.medbook.domain.Specialite;
import ma.upf.info5.medbook.exception.ConflictException;
import ma.upf.info5.medbook.exception.ResourceNotFoundException;
import ma.upf.info5.medbook.repository.MedecinRepository;
import ma.upf.info5.medbook.repository.SpecialiteRepository;
import ma.upf.info5.medbook.web.dto.SpecialiteRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SpecialiteServiceTest {

    @Mock
    private SpecialiteRepository specialites;
    @Mock
    private MedecinRepository medecins;
    @InjectMocks
    private SpecialiteService service;

    @Test
    void creer() {
        when(specialites.save(any(Specialite.class))).thenAnswer(inv -> inv.getArgument(0));
        assertThat(service.creer(new SpecialiteRequest("neuro", "Neurologie")).code()).isEqualTo("NEURO");
    }

    @Test
    void codeDejaExistant() {
        when(specialites.existsByCodeIgnoreCase("CARDIO")).thenReturn(true);
        assertThatThrownBy(() -> service.creer(new SpecialiteRequest("cardio", "x"))).isInstanceOf(ConflictException.class);
    }

    @Test
    void modifierLibelleSansChangerLeCode() {
        Specialite s = Fixtures.cardio();
        when(specialites.findById(1L)).thenReturn(Optional.of(s));
        service.modifier(1L, new SpecialiteRequest("CARDIO", "Cardiologie interventionnelle"));
        assertThat(s.getLibelle()).isEqualTo("Cardiologie interventionnelle");
    }

    @Test
    void modifierVersUnCodePris() {
        when(specialites.findById(1L)).thenReturn(Optional.of(Fixtures.cardio()));
        when(specialites.existsByCodeIgnoreCase("GEN")).thenReturn(true);
        assertThatThrownBy(() -> service.modifier(1L, new SpecialiteRequest("GEN", "x"))).isInstanceOf(ConflictException.class);
    }

    @Test
    void supprimerSpecialiteUtilisee() {
        when(specialites.findById(1L)).thenReturn(Optional.of(Fixtures.cardio()));
        when(medecins.countBySpecialiteId(1L)).thenReturn(3L);
        assertThatThrownBy(() -> service.supprimer(1L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void supprimer() {
        Specialite s = Fixtures.cardio();
        when(specialites.findById(1L)).thenReturn(Optional.of(s));
        service.supprimer(1L);
        verify(specialites).delete(s);
    }

    @Test
    void listerEtTrouver() {
        when(specialites.findAll()).thenReturn(List.of(Fixtures.cardio()));
        when(specialites.findById(1L)).thenReturn(Optional.of(Fixtures.cardio()));
        when(specialites.findById(2L)).thenReturn(Optional.empty());
        assertThat(service.lister()).hasSize(1);
        assertThat(service.trouver(1L).libelle()).isEqualTo("Cardiologie");
        assertThatThrownBy(() -> service.trouver(2L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
