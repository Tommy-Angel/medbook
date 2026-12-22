package ma.upf.info5.medbook.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.upf.info5.medbook.service.MedecinService;
import ma.upf.info5.medbook.service.RendezVousService;
import ma.upf.info5.medbook.web.dto.MedecinRequest;
import ma.upf.info5.medbook.web.dto.MedecinResponse;
import ma.upf.info5.medbook.web.dto.PlanningResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/medecins")
@Tag(name = "Medecins")
public class MedecinController {

    private final MedecinService service;
    private final RendezVousService rendezVousService;

    public MedecinController(MedecinService service, RendezVousService rendezVousService) {
        this.service = service;
        this.rendezVousService = rendezVousService;
    }

    @GetMapping
    @Operation(summary = "Lister / filtrer les medecins par nom et code specialite")
    public List<MedecinResponse> rechercher(@RequestParam(required = false) String nom,
                                            @RequestParam(required = false) String specialite) {
        return service.rechercher(nom, specialite);
    }

    @GetMapping("/{id}")
    public MedecinResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @GetMapping("/{id}/planning")
    @Operation(summary = "Planning journalier d'un praticien")
    public PlanningResponse planning(@PathVariable Long id,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return rendezVousService.planning(id, date);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MedecinResponse creer(@Valid @RequestBody MedecinRequest req) {
        return service.creer(req);
    }

    @PutMapping("/{id}")
    public MedecinResponse modifier(@PathVariable Long id, @Valid @RequestBody MedecinRequest req) {
        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }
}
