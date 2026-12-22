package ma.upf.info5.medbook.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.upf.info5.medbook.domain.StatutRendezVous;
import ma.upf.info5.medbook.service.RendezVousService;
import ma.upf.info5.medbook.web.dto.AnnulationRequest;
import ma.upf.info5.medbook.web.dto.RendezVousRequest;
import ma.upf.info5.medbook.web.dto.RendezVousResponse;
import ma.upf.info5.medbook.web.dto.ReportRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/rendez-vous")
@Tag(name = "Rendez-vous")
public class RendezVousController {

    private final RendezVousService service;

    public RendezVousController(RendezVousService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Filtrer les rendez-vous (medecin, patient, specialite, date, statut)")
    public List<RendezVousResponse> rechercher(
            @RequestParam(required = false) Long medecinId,
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) String specialite,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) StatutRendezVous statut) {
        return service.rechercher(medecinId, patientId, specialite, date, statut);
    }

    @GetMapping("/{id}")
    public RendezVousResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Reserver un creneau (controle horaires + double reservation)")
    public RendezVousResponse reserver(@Valid @RequestBody RendezVousRequest req) {
        return service.reserver(req);
    }

    @PatchMapping("/{id}/report")
    @Operation(summary = "Reporter un rendez-vous planifie")
    public RendezVousResponse reporter(@PathVariable Long id, @Valid @RequestBody ReportRequest req) {
        return service.reporter(id, req.nouvelleDateHeure());
    }

    @PatchMapping("/{id}/annulation")
    @Operation(summary = "Annuler un rendez-vous (motif obligatoire)")
    public RendezVousResponse annuler(@PathVariable Long id, @Valid @RequestBody AnnulationRequest req) {
        return service.annuler(id, req.motif());
    }

    @PatchMapping("/{id}/terminer")
    public RendezVousResponse terminer(@PathVariable Long id) {
        return service.terminer(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }
}
