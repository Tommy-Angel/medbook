package ma.upf.info5.medbook.service;

import ma.upf.info5.medbook.domain.Medecin;
import ma.upf.info5.medbook.exception.ConflictException;
import ma.upf.info5.medbook.exception.ResourceNotFoundException;
import ma.upf.info5.medbook.repository.MedecinRepository;
import ma.upf.info5.medbook.repository.RendezVousRepository;
import ma.upf.info5.medbook.repository.SpecialiteRepository;
import ma.upf.info5.medbook.web.dto.MedecinRequest;
import ma.upf.info5.medbook.web.dto.MedecinResponse;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedecinServiceTest {

    @Mock
    private MedecinRepository medecins;
    @Mock
    private SpecialiteRepository specialites;
    @Mock
    private RendezVousRepository rendezVous;
    @InjectMocks
    private MedecinService service;

    private final MedecinRequest requete =
            new MedecinRequest("Alaoui", "Karim", "K.Alaoui@MedBook.ma", "0612345678", 1L);

    @Test
    void creerNormaliseEmail() {
        when(medecins.existsByEmailIgnoreCase(requete.email())).thenReturn(false);
        when(specialites.findById(1L)).thenReturn(Optional.of(Fixtures.cardio()));
        when(medecins.save(any(Medecin.class))).thenAnswer(inv -> inv.getArgument(0));

        MedecinResponse res = service.creer(requete);

        assertThat(res.email()).isEqualTo("k.alaoui@medbook.ma");
        assertThat(res.specialite().code()).isEqualTo("CARDIO");
    }

    @Test
    void creerAvecEmailDejaPris() {
        when(medecins.existsByEmailIgnoreCase(requete.email())).thenReturn(true);
        assertThatThrownBy(() -> service.creer(requete)).isInstanceOf(ConflictException.class);
        verify(medecins, never()).save(any());
    }

    @Test
    void creerAvecSpecialiteInconnue() {
        when(specialites.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.creer(requete))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Specialite");
    }

    @Test
    void modifier() {
        Medecin m = Fixtures.medecin(4L);
        when(medecins.findById(4L)).thenReturn(Optional.of(m));
        when(specialites.findById(1L)).thenReturn(Optional.of(Fixtures.cardio()));
        var req = new MedecinRequest("Alaoui", "Karim", "karim@medbook.ma", "0700000000", 1L);

        MedecinResponse res = service.modifier(4L, req);

        assertThat(res.email()).isEqualTo("karim@medbook.ma");
        assertThat(m.getTelephone()).isEqualTo("0700000000");
    }

    @Test
    void modifierAvecEmailDUnAutreMedecin() {
        when(medecins.findById(4L)).thenReturn(Optional.of(Fixtures.medecin(4L)));
        when(medecins.existsByEmailIgnoreCaseAndIdNot(requete.email(), 4L)).thenReturn(true);
        assertThatThrownBy(() -> service.modifier(4L, requete)).isInstanceOf(ConflictException.class);
    }

    @Test
    void supprimerUnMedecinQuiADesRendezVous() {
        when(medecins.findById(4L)).thenReturn(Optional.of(Fixtures.medecin(4L)));
        when(rendezVous.existsByMedecinId(4L)).thenReturn(true);
        assertThatThrownBy(() -> service.supprimer(4L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void supprimer() {
        Medecin m = Fixtures.medecin(4L);
        when(medecins.findById(4L)).thenReturn(Optional.of(m));
        service.supprimer(4L);
        verify(medecins).delete(m);
    }

    @Test
    void rechercheIgnoreLesFiltresVides() {
        when(medecins.rechercher(null, "CARDIO")).thenReturn(List.of(Fixtures.medecin(4L)));
        assertThat(service.rechercher("  ", " CARDIO ")).hasSize(1);
    }

    @Test
    void trouverInconnu() {
        when(medecins.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.trouver(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void trouver() {
        when(medecins.findById(4L)).thenReturn(Optional.of(Fixtures.medecin(4L)));
        assertThat(service.trouver(4L).nom()).isEqualTo("Alaoui");
    }
}
