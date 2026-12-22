package ma.upf.info5.medbook.service;

import ma.upf.info5.medbook.domain.Medecin;
import ma.upf.info5.medbook.domain.Patient;
import ma.upf.info5.medbook.domain.RendezVous;
import ma.upf.info5.medbook.domain.Specialite;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Objets de test reutilises par les tests unitaires. */
final class Fixtures {

    private Fixtures() {
    }

    static Specialite cardio() {
        Specialite s = new Specialite("CARDIO", "Cardiologie");
        s.setId(1L);
        return s;
    }

    static Medecin medecin(Long id) {
        Medecin m = new Medecin("Alaoui", "Karim", "k.alaoui@medbook.ma", "0612345678", cardio());
        m.setId(id);
        return m;
    }

    static Patient patient(Long id) {
        Patient p = new Patient("Bennani", "Salma", "CD12345" + id, "salma" + id + "@mail.com", "0698765432",
                LocalDate.of(1998, 4, 12));
        p.setId(id);
        return p;
    }

    static RendezVous rdv(Long id, Medecin m, Patient p, LocalDateTime debut, int duree) {
        RendezVous r = new RendezVous(m, p, debut, duree, "Consultation");
        r.setId(id);
        return r;
    }
}
