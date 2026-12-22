package ma.upf.info5.medbook.service;

import ma.upf.info5.medbook.domain.Specialite;
import ma.upf.info5.medbook.exception.ConflictException;
import ma.upf.info5.medbook.exception.ResourceNotFoundException;
import ma.upf.info5.medbook.repository.MedecinRepository;
import ma.upf.info5.medbook.repository.SpecialiteRepository;
import ma.upf.info5.medbook.web.dto.SpecialiteRequest;
import ma.upf.info5.medbook.web.dto.SpecialiteResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class SpecialiteService {

    private final SpecialiteRepository specialites;
    private final MedecinRepository medecins;

    public SpecialiteService(SpecialiteRepository specialites, MedecinRepository medecins) {
        this.specialites = specialites;
        this.medecins = medecins;
    }

    @Transactional(readOnly = true)
    public List<SpecialiteResponse> lister() {
        return specialites.findAll().stream().map(SpecialiteResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public SpecialiteResponse trouver(Long id) {
        return SpecialiteResponse.of(charger(id));
    }

    public SpecialiteResponse creer(SpecialiteRequest req) {
        String code = req.code().toUpperCase();
        if (specialites.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("La specialite " + code + " existe deja");
        }
        return SpecialiteResponse.of(specialites.save(new Specialite(code, req.libelle())));
    }

    public SpecialiteResponse modifier(Long id, SpecialiteRequest req) {
        Specialite s = charger(id);
        String code = req.code().toUpperCase();
        if (!s.getCode().equalsIgnoreCase(code) && specialites.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("La specialite " + code + " existe deja");
        }
        s.setCode(code);
        s.setLibelle(req.libelle());
        return SpecialiteResponse.of(s);
    }

    public void supprimer(Long id) {
        Specialite s = charger(id);
        if (medecins.countBySpecialiteId(id) > 0) {
            throw new ConflictException("Des medecins sont rattaches a la specialite " + s.getCode());
        }
        specialites.delete(s);
    }

    Specialite charger(Long id) {
        return specialites.findById(id).orElseThrow(() -> new ResourceNotFoundException("Specialite", id));
    }
}
