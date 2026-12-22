package ma.upf.info5.medbook.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import ma.upf.info5.medbook.service.SpecialiteService;
import ma.upf.info5.medbook.web.dto.SpecialiteRequest;
import ma.upf.info5.medbook.web.dto.SpecialiteResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/specialites")
@Tag(name = "Specialites")
public class SpecialiteController {

    private final SpecialiteService service;

    public SpecialiteController(SpecialiteService service) {
        this.service = service;
    }

    @GetMapping
    public List<SpecialiteResponse> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    public SpecialiteResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SpecialiteResponse creer(@Valid @RequestBody SpecialiteRequest req) {
        return service.creer(req);
    }

    @PutMapping("/{id}")
    public SpecialiteResponse modifier(@PathVariable Long id, @Valid @RequestBody SpecialiteRequest req) {
        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }
}
