package ma.upf.info5.medbook.config;

import ma.upf.info5.medbook.domain.Medecin;
import ma.upf.info5.medbook.domain.Patient;
import ma.upf.info5.medbook.domain.RendezVous;
import ma.upf.info5.medbook.domain.Specialite;
import ma.upf.info5.medbook.domain.StatutRendezVous;
import ma.upf.info5.medbook.repository.MedecinRepository;
import ma.upf.info5.medbook.repository.PatientRepository;
import ma.upf.info5.medbook.repository.RendezVousRepository;
import ma.upf.info5.medbook.repository.RendezVousSpecifications;
import ma.upf.info5.medbook.repository.SpecialiteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Cabinet fictif pour les demonstrations, actif seulement avec MEDBOOK_DEMO=true.
 * A chaque demarrage, les jours encore vides des deux semaines a venir recoivent des rendez-vous.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "medbook.demo", havingValue = "true")
public class DonneesDemo implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DonneesDemo.class);
    private static final int JOURS = 14;

    /** prenom, nom, email, telephone, code de la specialite. */
    private static final List<List<String>> MEDECINS = List.of(
            List.of("Karim", "Berrada", "k.berrada@medbook.example", "0661223310", "GEN"),
            List.of("Hajar", "Alaoui", "h.alaoui@medbook.example", "0661223311", "GEN"),
            List.of("Salma", "Bennis", "s.bennis@medbook.example", "0661223312", "CARDIO"),
            List.of("Youssef", "Tazi", "y.tazi@medbook.example", "0661223313", "CARDIO"),
            List.of("Imane", "Sqalli", "i.sqalli@medbook.example", "0661223314", "DERMA"),
            List.of("Nadia", "El Fassi", "n.elfassi@medbook.example", "0661223315", "PEDIA"),
            List.of("Omar", "Lahlou", "o.lahlou@medbook.example", "0661223316", "OPHTA"));

    /** prenom, nom, CIN, date de naissance. */
    private static final List<List<String>> PATIENTS = List.of(
            List.of("Aya", "Benjelloun", "CD920345", "1998-04-12"),
            List.of("Mehdi", "Chraibi", "CD921076", "1985-09-03"),
            List.of("Zineb", "Ouazzani", "CD921807", "1991-01-27"),
            List.of("Anas", "Kettani", "CD922538", "2016-06-18"),
            List.of("Khadija", "Mernissi", "CD923269", "1957-11-05"),
            List.of("Rachid", "Filali", "CD924000", "1963-02-14"),
            List.of("Lina", "Bouayad", "CD924731", "2019-08-30"),
            List.of("Hamza", "Guessous", "CD925462", "1994-12-21"),
            List.of("Sofia", "Benkirane", "CD926193", "1979-05-09"),
            List.of("Ilyas", "Skalli", "CD926924", "2014-03-16"),
            List.of("Meryem", "Tahiri", "CD927655", "1988-07-24"),
            List.of("Driss", "Amrani", "CD928386", "1951-10-02"));

    /** Pour chaque medecin, dans l'ordre de la liste : heure de debut et duree en minutes. */
    private static final int[][][] JOURNEE = {
        {{480, 30}, {525, 30}, {600, 45}, {675, 30}, {840, 30}, {900, 60}},
        {{540, 30}, {585, 30}, {660, 30}, {870, 45}, {960, 30}},
        {{510, 45}, {570, 60}, {660, 30}, {855, 45}, {930, 30}},
        {{600, 30}, {645, 45}, {900, 30}, {945, 60}},
        {{540, 15}, {555, 30}, {630, 30}, {840, 30}, {885, 30}},
        {{480, 30}, {510, 30}, {555, 30}, {645, 30}, {840, 45}, {915, 30}},
        {{600, 30}, {660, 45}, {930, 30}},
    };
    private static final List<String> MOTIFS = List.of("Controle", "Premiere visite", "Suivi", "Bilan annuel",
            "Renouvellement d'ordonnance");

    private final SpecialiteRepository specialites;
    private final MedecinRepository medecins;
    private final PatientRepository patients;
    private final RendezVousRepository rendezVous;
    private final Clock clock;

    public DonneesDemo(SpecialiteRepository specialites, MedecinRepository medecins, PatientRepository patients,
                       RendezVousRepository rendezVous, Clock clock) {
        this.specialites = specialites;
        this.medecins = medecins;
        this.patients = patients;
        this.rendezVous = rendezVous;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        List<Medecin> equipe = creerMedecins();
        List<Patient> fichier = creerPatients();
        LocalDate aujourdhui = LocalDate.now(clock);
        int total = 0;
        for (int i = 0; i < JOURS; i++) {
            LocalDate jour = aujourdhui.plusDays(i);
            if (jour.getDayOfWeek() != DayOfWeek.SUNDAY && jourVide(jour)) {
                total += remplir(jour, i, equipe, fichier);
            }
        }
        LOG.info("Donnees de demonstration : {} rendez-vous ajoutes", total);
    }

    private boolean jourVide(LocalDate jour) {
        return rendezVous.count(RendezVousSpecifications.filtrer(null, null, null, jour, null)) == 0;
    }

    private List<Medecin> creerMedecins() {
        List<Medecin> existants = medecins.findAll();
        List<Medecin> equipe = new ArrayList<>();
        for (List<String> m : MEDECINS) {
            equipe.add(existants.stream().filter(x -> x.getEmail().equalsIgnoreCase(m.get(2))).findFirst()
                    .orElseGet(() -> medecins.save(new Medecin(m.get(1), m.get(0), m.get(2), m.get(3),
                            specialite(m.get(4))))));
        }
        return equipe;
    }

    private Specialite specialite(String code) {
        return specialites.findByCodeIgnoreCase(code)
                .orElseGet(() -> specialites.save(new Specialite(code, code)));
    }

    private List<Patient> creerPatients() {
        List<Patient> existants = patients.findAll();
        List<Patient> fichier = new ArrayList<>();
        for (List<String> p : PATIENTS) {
            String email = (p.get(0) + "." + p.get(1) + "@exemple.ma").toLowerCase();
            fichier.add(existants.stream().filter(x -> x.getCin().equalsIgnoreCase(p.get(2))).findFirst()
                    .orElseGet(() -> patients.save(new Patient(p.get(1), p.get(0), p.get(2), email, "0655443100",
                            LocalDate.parse(p.get(3))))));
        }
        return fichier;
    }

    /** Le decalage fait varier les journees. Un patient n'est jamais place deux fois en meme temps. */
    private int remplir(LocalDate jour, int decalage, List<Medecin> equipe, List<Patient> fichier) {
        LocalDateTime maintenant = LocalDateTime.now(clock);
        List<RendezVous> places = new ArrayList<>();
        int numero = decalage;
        for (int m = 0; m < equipe.size(); m++) {
            for (int[] creneau : JOURNEE[m]) {
                numero++;
                if (decalage > 0 && numero % 4 == 0) {
                    continue;
                }
                LocalDateTime debut = jour.atStartOfDay().plusMinutes(creneau[0]);
                LocalDateTime fin = debut.plusMinutes(creneau[1]);
                Patient patient = patientLibre(fichier, places, numero, debut, fin);
                RendezVous rdv = new RendezVous(equipe.get(m), patient, debut, creneau[1],
                        MOTIFS.get(numero % MOTIFS.size()));
                if (fin.isBefore(maintenant)) {
                    rdv.setStatut(StatutRendezVous.TERMINE);
                }
                places.add(rdv);
            }
        }
        rendezVous.saveAll(places);
        return places.size();
    }

    private Patient patientLibre(List<Patient> fichier, List<RendezVous> places, int numero, LocalDateTime debut,
                                 LocalDateTime fin) {
        for (int i = 0; i < fichier.size(); i++) {
            Patient candidat = fichier.get((numero * 5 + i) % fichier.size());
            boolean pris = places.stream().anyMatch(r -> r.getPatient() == candidat
                    && debut.isBefore(r.getFin()) && r.getDateHeure().isBefore(fin));
            if (!pris) {
                return candidat;
            }
        }
        throw new IllegalStateException("Pas assez de patients de demonstration");
    }
}
