// Site des patients : accueil, prise de rendez-vous en trois etapes, suivi de ses rendez-vous.
import { api } from './api.js';
import {
  el, OUVERTURE, FERMETURE, iso, depuisIso, plusJours, heure, minutes, jourLong, jourCourt, nomSpecialite, couleur,
  messageClair, annoncer, afficherErreurs, champ,
} from './outils.js';

const DUREE = 30;
const JOURS = 6;
const APERCU = 5; // horaires montres par jour avant « Voir tous les horaires »
const contenu = document.getElementById('contenu');
let medecins = [];
let specialites = [];
const jours = new Map(); // date ISO -> rendez-vous prevus ce jour
const choix = { specialite: null, medecin: null, date: null, debut: null, semaine: 0 };

// ---------- creneaux libres ----------

/** Les prochains jours ouverts (le cabinet ferme le dimanche). */
function joursOuverts(nombre, saut = 0) {
  const liste = [];
  const n = new Date();
  let d = new Date(n.getFullYear(), n.getMonth(), n.getDate());
  if (n.getHours() * 60 + n.getMinutes() > FERMETURE - DUREE) d = plusJours(d, 1);
  while (liste.length < nombre + saut) {
    if (d.getDay() !== 0) liste.push(d);
    d = plusJours(d, 1);
  }
  return liste.slice(saut);
}

async function chargerJours(dates, forcer = false) {
  await Promise.all(dates.map(iso).filter((d) => forcer || !jours.has(d)).map(async (date) => {
    jours.set(date, await api.rendezVous({ date, statut: 'PLANIFIE' }));
  }));
}

function libre(medecinId, date, debut) {
  if (new Date(`${date}T${heure(debut)}:00`) <= new Date()) return false;
  return !(jours.get(date) || []).some((r) => r.medecinId === medecinId
    && debut < minutes(r.fin) && minutes(r.dateHeure) < debut + DUREE);
}

function creneaux(medecinId, date) {
  const liste = [];
  for (let t = OUVERTURE; t <= FERMETURE - DUREE; t += DUREE) if (libre(medecinId, date, t)) liste.push(t);
  return liste;
}

function prochain(liste) {
  for (const d of joursOuverts(JOURS)) {
    const possibles = liste.flatMap((m) => creneaux(m.id, iso(d)).slice(0, 1).map((debut) => ({ medecin: m, date: iso(d), debut })));
    if (possibles.length) return possibles.sort((a, b) => a.debut - b.debut)[0];
  }
  return null;
}

function quand(date, debut) {
  const aujourdhui = new Date();
  if (date === iso(aujourdhui)) return `aujourd'hui à ${heure(debut)}`;
  if (date === iso(plusJours(aujourdhui, 1))) return `demain à ${heure(debut)}`;
  return `${jourLong(depuisIso(date)).toLowerCase()} à ${heure(debut)}`;
}

const nomMedecin = (m) => `Dr ${m.prenom} ${m.nom}`;
const deSpecialite = (s) => medecins.filter((m) => m.specialite.code === s.code);

// ---------- accueil ----------

function accueil() {
  const premier = prochain(medecins);
  contenu.replaceChildren(
    el('section', { class: 'accroche' },
      el('div', { class: 'accroche-texte' },
        el('h1', {}, 'Votre médecin à\u00a0Fès, sans attendre au téléphone'),
        el('p', {}, premier ? `Le prochain créneau libre est ${quand(premier.date, premier.debut)}, avec ${nomMedecin(premier.medecin)}.`
          : 'Choisissez une spécialité et un horaire. La réservation est immédiate.'),
        el('a', { class: 'bouton plein grand', href: '#reserver' }, 'Prendre rendez-vous')),
      mur()),
    el('section', { class: 'specialites' },
      el('h2', {}, 'De quel médecin avez-vous besoin ?'),
      el('ul', {}, specialites.filter((s) => deSpecialite(s).length).map((s) => {
        const p = prochain(deSpecialite(s));
        return el('li', {}, el('a', { href: `#reserver/${s.code}` },
          el('i', { class: `pastille ${couleur(s.code)}`, 'aria-hidden': 'true' }),
          el('b', {}, nomSpecialite(s)),
          el('span', {}, p ? `Libre ${quand(p.date, p.debut)}` : 'Complet cette semaine')));
      }))),
    equipeMedicale(), visite(), questions(),
    el('section', { class: 'final' },
      el('h2', {}, 'Choisissez votre horaire'),
      el('a', { class: 'bouton grand', href: '#reserver' }, 'Prendre rendez-vous')),
    pied());
}

/** Les medecins du cabinet, avec leur premier creneau libre. */
function equipeMedicale() {
  return el('section', { class: 'equipe' },
    el('h2', {}, 'Les médecins du cabinet'),
    el('ul', {}, medecins.map((m) => {
      const p = prochain([m]);
      return el('li', {}, el('a', { href: `#reserver/${m.specialite.code}` },
        el('i', { class: `portrait ${couleur(m.specialite.code)}`, 'aria-hidden': 'true' }, `${m.prenom[0]}${m.nom[0]}`),
        el('b', {}, nomMedecin(m)),
        el('span', {}, nomSpecialite(m.specialite)),
        el('span', { class: 'libre' }, p ? `Libre ${quand(p.date, p.debut)}` : 'Complet cette semaine')));
    })));
}

function visite() {
  const etapes = [
    ['Vous choisissez', 'Une spécialité, un médecin, un horaire. Seuls les créneaux libres sont affichés.'],
    ['Vous confirmez', "Votre CIN et votre date de naissance suffisent. À la première visite, on vous demande aussi votre nom et votre email."],
    ['Vous venez', 'Le cabinet voit votre rendez-vous tout de suite. La consultation dure 30 minutes.'],
  ];
  return el('section', { class: 'visite' },
    el('h2', {}, 'Réserver prend une minute'),
    el('ol', {}, etapes.map(([titre, texte]) => el('li', {}, el('h3', {}, titre), el('p', {}, texte)))));
}

function questions() {
  const liste = [
    ['Faut-il créer un compte ?', 'Non. Le cabinet vous reconnaît avec votre CIN et votre date de naissance.'],
    ['Comment annuler ?', 'Ouvrez « Mes rendez-vous », puis « Annuler ». Le créneau est rendu à un autre patient.'],
    ['Et si mon horaire est pris entre-temps ?', 'Le site vous le dit tout de suite et vous propose les autres horaires.'],
    ['Quels sont les jours ouverts ?', 'Du lundi au samedi, de 8 h à 18 h. Le cabinet est fermé le dimanche.'],
  ];
  return el('section', { class: 'questions' },
    el('h2', {}, 'Avant de venir'),
    el('div', {}, liste.map(([q, rep]) => el('details', {}, el('summary', {}, q), el('p', {}, rep)))));
}

function pied() {
  return el('footer', { class: 'pied' },
    el('p', {}, 'MedBook, cabinet médical, Fès'),
    el('p', {}, 'Ouvert du lundi au samedi, de 8 h à 18 h'),
    el('p', {}, 'En cas d\'urgence, appelez le 15 ou le 141.'));
}

/**
 * Le mur de zellige. Chaque etoile est un vrai creneau : allumee s'il est libre, sombre s'il est pris.
 * Les specialites sont rangees en anneaux, du centre vers le bord, pour former une rosace.
 */
function mur() {
  const N = 11;
  const T = 60;
  const ns = 'http://www.w3.org/2000/svg';
  const presentes = specialites.filter((s) => deSpecialite(s).length);
  const reserve = new Map(presentes.map((s) => [s.code, joursOuverts(JOURS).flatMap((d) => {
    const date = iso(d);
    const liste = [];
    for (let t = OUVERTURE; t <= FERMETURE - DUREE; t += DUREE) {
      deSpecialite(s).forEach((m) => {
        if (new Date(`${date}T${heure(t)}:00`) > new Date()) liste.push({ m, date, t, ok: libre(m.id, date, t) });
      });
    }
    return liste;
  })]));

  const svg = document.createElementNS(ns, 'svg');
  svg.setAttribute('viewBox', `0 0 ${N * T} ${N * T}`);
  svg.setAttribute('preserveAspectRatio', 'xMidYMid slice');
  svg.setAttribute('aria-hidden', 'true');
  const forme = (d, classe) => {
    const p = document.createElementNS(ns, 'path');
    p.setAttribute('d', d);
    p.setAttribute('class', classe);
    svg.append(p);
    return p;
  };
  for (let x = 0; x <= N; x += 1) {
    for (let y = 0; y <= N; y += 1) forme(losange(x * T, y * T, T * 0.29), 'croix');
  }
  const legende = el('p', { class: 'legende' });
  const texte = 'Chaque étoile allumée est un créneau libre.';
  legende.textContent = texte;
  const milieu = (N - 1) / 2;
  for (let y = 0; y < N && presentes.length; y += 1) {
    for (let x = 0; x < N; x += 1) {
      const dx = Math.abs(x - milieu);
      const dy = Math.abs(y - milieu);
      const anneau = Math.round(Math.max(dx, dy, (dx + dy) * 0.72));
      const c = reserve.get(presentes[anneau % presentes.length].code).shift();
      const p = forme(etoile(x * T + T / 2, y * T + T / 2, T / 2), `email ${c?.ok ? couleur(c.m.specialite.code) : 'nu'}`);
      if (!c?.ok) continue;
      p.addEventListener('pointerenter', () => { legende.textContent = `${jourLong(depuisIso(c.date))}, ${heure(c.t)}, ${nomMedecin(c.m)}`; });
      p.addEventListener('click', () => {
        Object.assign(choix, { specialite: c.m.specialite.code, medecin: c.m, date: c.date, debut: c.t });
        location.hash = '#reserver/coordonnees';
      });
    }
  }
  svg.addEventListener('pointerleave', () => { legende.textContent = texte; });
  return el('div', { class: 'mur' }, svg, legende);
}

function etoile(x, y, rayon) {
  const points = Array.from({ length: 16 }, (_, i) => {
    const a = (Math.PI / 8) * i;
    const d = i % 2 ? rayon * 0.765 : rayon;
    return `${(x + d * Math.cos(a)).toFixed(1)} ${(y + d * Math.sin(a)).toFixed(1)}`;
  });
  return `M${points.join('L')}Z`;
}

function losange(x, y, r) {
  const c = r * 0.37;
  return `M${x} ${y - r}L${x + c} ${y - c}L${x + r} ${y}L${x + c} ${y + c}L${x} ${y + r}L${x - c} ${y + c}L${x - r} ${y}L${x - c} ${y - c}Z`;
}

// ---------- reservation ----------

function etape(numero, titre, retour, ...corps) {
  contenu.replaceChildren(el('section', { class: 'parcours' },
    el('div', { class: 'parcours-tete' },
      retour ? el('a', { class: 'lien', href: retour }, 'Retour') : null,
      el('p', {}, `Étape ${numero} sur 3`)),
    el('h1', { tabindex: '-1' }, titre), ...corps));
}

function etapeSpecialite() {
  etape(1, 'De quel médecin avez-vous besoin ?', '#accueil',
    el('ul', { class: 'grands-choix' }, specialites.filter((s) => deSpecialite(s).length).map((s) => {
      const p = prochain(deSpecialite(s));
      return el('li', {}, el('a', { href: `#reserver/${s.code}` },
        el('i', { class: `pastille ${couleur(s.code)}`, 'aria-hidden': 'true' }), el('b', {}, nomSpecialite(s)),
        el('span', {}, p ? `Libre ${quand(p.date, p.debut)}` : 'Complet cette semaine')));
    })));
}

async function etapeCreneau(code) {
  const s = specialites.find((x) => x.code === code);
  if (!s) { location.hash = '#reserver'; return; }
  if (choix.specialite !== code) Object.assign(choix, { specialite: code, medecin: null, semaine: 0 });
  const dates = joursOuverts(JOURS, choix.semaine * JOURS);
  await chargerJours(dates, true);
  const equipe = deSpecialite(s);

  const semaine = (n) => { choix.semaine = n; etapeCreneau(code); };
  etape(2, 'Choisissez un horaire', '#reserver',
    el('div', { class: 'semaines' },
      el('p', {}, `${nomSpecialite(s)}, du ${jourLong(dates[0]).toLowerCase()} au ${jourLong(dates.at(-1)).toLowerCase()}`),
      el('div', { class: 'actions' },
        el('button', { type: 'button', class: 'bouton', disabled: choix.semaine === 0, onclick: () => semaine(choix.semaine - 1) }, 'Plus tôt'),
        el('button', { type: 'button', class: 'bouton', disabled: choix.semaine >= 7, onclick: () => semaine(choix.semaine + 1) }, 'Plus tard'))),
    equipe.map((m) => el('article', { class: 'praticien' },
      el('h2', {}, el('i', { class: `pastille ${couleur(s.code)}`, 'aria-hidden': 'true' }), nomMedecin(m)),
      el('div', { class: 'jours' }, dates.map((d) => {
        const libres = creneaux(m.id, iso(d));
        return el('div', {}, el('h3', {}, jourCourt(d), ' ', el('b', {}, String(d.getDate()))),
          libres.length ? libres.map((t, i) => el('button', {
            type: 'button', class: i >= APERCU ? 'suite' : null, 'aria-label': `${jourLong(d)} à ${heure(t)} avec ${nomMedecin(m)}`,
            onclick: () => { Object.assign(choix, { medecin: m, date: iso(d), debut: t }); location.hash = '#reserver/coordonnees'; },
          }, heure(t))) : el('p', {}, 'Complet'));
      })),
      el('button', { type: 'button', class: 'lien', onclick: (e) => { e.target.closest('.praticien').classList.add('ouvert'); e.target.remove(); } },
        'Voir tous les horaires'))));
}

function etapeCoordonnees() {
  if (!choix.medecin || !choix.date) { location.hash = '#reserver'; return; }
  const { medecin: m, date, debut } = choix;
  const nouveau = el('div', { class: 'nouveau-patient', hidden: true },
    el('p', {}, "C'est votre première visite. Il nous manque quelques informations."),
    el('div', { class: 'deux' }, champ('Prénom', el('input', { name: 'prenom', autocomplete: 'given-name', maxlength: 60 })),
      champ('Nom', el('input', { name: 'nom', autocomplete: 'family-name', maxlength: 60 }))),
    champ('Email', el('input', { name: 'email', type: 'email', autocomplete: 'email', maxlength: 120 })),
    champ('Téléphone', el('input', { name: 'telephone', type: 'tel', autocomplete: 'tel', placeholder: '0612345678' }), 'Facultatif'));
  const bouton = el('button', { class: 'bouton plein grand' }, 'Confirmer le rendez-vous');
  const form = el('form', { novalidate: true }, el('p', { class: 'erreur-form', role: 'alert' }),
    el('div', { class: 'deux' },
      champ('CIN', el('input', { name: 'cin', placeholder: 'CD123456', autocomplete: 'off' })),
      champ('Date de naissance', el('input', { name: 'dateNaissance', type: 'date', max: iso(new Date()) }))),
    nouveau,
    champ('Motif de la visite', el('input', { name: 'motif', maxlength: 255 }), 'Facultatif, le médecin le verra avant la consultation'),
    bouton);

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const f = form.elements;
    afficherErreurs(form, null);
    bouton.disabled = true;
    try {
      const patient = await identifier(f, nouveau);
      if (!patient) return;
      const rdv = await api.reserver({
        medecinId: m.id, patientId: patient.id, dateHeure: `${date}T${heure(debut)}:00`, dureeMinutes: DUREE,
        motif: f.motif.value.trim() || null,
      });
      jours.delete(date);
      confirmation(rdv);
    } catch (err) {
      afficherErreurs(form, err);
      if (err.status === 409 && /medecin/.test(err.message)) {
        jours.delete(date);
        form.querySelector('.erreur-form').replaceChildren('Ce créneau vient d\'être pris. ',
          el('a', { href: `#reserver/${m.specialite.code}` }, 'Choisir un autre horaire'));
      }
    } finally {
      bouton.disabled = false;
    }
  });

  etape(3, 'Vos coordonnées', `#reserver/${m.specialite.code}`,
    el('div', { class: 'coordonnees' }, form, recapitulatif(m, date, debut)));
}

function recapitulatif(m, date, debut) {
  return el('aside', { class: 'recap' },
    el('p', { class: 'recap-heure' }, heure(debut)), el('p', { class: 'recap-jour' }, jourLong(depuisIso(date))),
    el('p', {}, el('i', { class: `pastille ${couleur(m.specialite.code)}`, 'aria-hidden': 'true' }), nomMedecin(m)),
    el('p', {}, `${nomSpecialite(m.specialite)}, ${DUREE} minutes`));
}

/** Retrouve le patient avec son CIN et sa date de naissance, ou le cree a sa premiere visite. */
async function identifier(f, nouveau) {
  const cin = f.cin.value.trim().toUpperCase();
  const dateNaissance = f.dateNaissance.value;
  const details = {};
  if (!/^[A-Z]{1,2}[0-9]{4,8}$/.test(cin)) details.cin = 'Écrivez votre CIN, par exemple CD123456.';
  if (!dateNaissance) details.dateNaissance = 'Indiquez votre date de naissance.';
  if (Object.keys(details).length) throw Object.assign(new Error('Formulaire incomplet'), { details });

  const connu = (await api.patients(cin)).find((p) => p.cin.toUpperCase() === cin);
  if (connu) {
    if (connu.dateNaissance !== dateNaissance) {
      throw Object.assign(new Error('Date incorrecte'), { details: { dateNaissance: 'Cette date ne correspond pas à ce CIN.' } });
    }
    return connu;
  }
  if (nouveau?.hidden) {
    nouveau.hidden = false;
    nouveau.querySelector('input').focus();
    return null;
  }
  if (!nouveau) throw new Error('Aucun patient avec ce CIN.');
  return api.creerPatient({
    prenom: f.prenom.value.trim(), nom: f.nom.value.trim(), cin, dateNaissance, email: f.email.value.trim(),
    telephone: f.telephone.value.trim() || null,
  });
}

function confirmation(rdv) {
  history.replaceState(null, '', '#confirme');
  const date = rdv.dateHeure.slice(0, 10);
  contenu.replaceChildren(el('section', { class: 'confirme' },
    el('div', { class: 'billet' },
      el('h1', { tabindex: '-1' }, "C'est réservé"),
      el('p', { class: 'recap-heure' }, heure(minutes(rdv.dateHeure))),
      el('p', { class: 'recap-jour' }, jourLong(depuisIso(date))),
      el('p', {}, `${rdv.medecin}, pour ${rdv.patient}`)),
    el('div', { class: 'actions' },
      el('button', { type: 'button', class: 'bouton plein', onclick: () => calendrier(rdv) }, 'Ajouter à mon calendrier'),
      el('a', { class: 'bouton', href: '#mes-rendez-vous' }, 'Voir mes rendez-vous'))));
  contenu.querySelector('h1').focus();
  window.scrollTo(0, 0);
}

/** Fichier .ics, lu par le calendrier du telephone, Google Agenda et Outlook. */
function calendrier(rdv) {
  const format = (s) => s.slice(0, 19).replace(/[-:]/g, '');
  const texte = ['BEGIN:VCALENDAR', 'VERSION:2.0', 'PRODID:-//MedBook//FR', 'BEGIN:VEVENT', `UID:medbook-${rdv.id}@medbook`,
    `DTSTAMP:${new Date().toISOString().slice(0, 19).replace(/[-:]/g, '')}Z`,
    `DTSTART:${format(rdv.dateHeure)}`, `DTEND:${format(rdv.fin)}`, `SUMMARY:Rendez-vous ${rdv.medecin}`, 'LOCATION:Cabinet MedBook\\, Fès',
    'END:VEVENT', 'END:VCALENDAR'].join('\r\n');
  const lien = el('a', { href: URL.createObjectURL(new Blob([texte], { type: 'text/calendar' })), download: 'rendez-vous-medbook.ics' });
  lien.click();
  URL.revokeObjectURL(lien.href);
}

// ---------- mes rendez-vous ----------

function mesRendezVous() {
  const zone = el('div', { class: 'mes-rdv' });
  const form = el('form', { novalidate: true }, el('p', { class: 'erreur-form', role: 'alert' }),
    el('div', { class: 'deux' }, champ('CIN', el('input', { name: 'cin', placeholder: 'CD123456', autocomplete: 'off' })),
      champ('Date de naissance', el('input', { name: 'dateNaissance', type: 'date', max: iso(new Date()) }))),
    el('button', { class: 'bouton plein grand' }, 'Voir mes rendez-vous'));
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const patient = await identifier(form.elements, null);
      afficherErreurs(form, null);
      await lister(patient, zone);
    } catch (err) {
      zone.replaceChildren();
      afficherErreurs(form, err);
    }
  });
  contenu.replaceChildren(el('section', { class: 'parcours' }, el('h1', { tabindex: '-1' }, 'Mes rendez-vous'), form, zone));
}

async function lister(patient, zone) {
  const aVenir = (await api.rendezVous({ patientId: patient.id, statut: 'PLANIFIE' })).filter((r) => new Date(r.dateHeure) > new Date());
  if (!aVenir.length) {
    zone.replaceChildren(el('p', {}, "Vous n'avez pas de rendez-vous à venir. "), el('a', { class: 'bouton', href: '#reserver' }, 'Prendre rendez-vous'));
    return;
  }
  zone.replaceChildren(el('ul', {}, aVenir.map((r) => {
    const ligne = el('li', {}, el('div', {}, el('b', {}, `${jourLong(depuisIso(r.dateHeure.slice(0, 10)))}, ${heure(minutes(r.dateHeure))}`), el('span', {}, r.medecin)));
    const bouton = el('button', { type: 'button', class: 'bouton danger' }, 'Annuler');
    bouton.addEventListener('click', async () => {
      if (!bouton.dataset.sur) {
        bouton.dataset.sur = '1';
        bouton.classList.add('plein');
        bouton.textContent = "Confirmer l'annulation";
        return;
      }
      try {
        await api.annuler(r.id, 'Annulé par le patient');
        jours.delete(r.dateHeure.slice(0, 10));
        annoncer('Rendez-vous annulé');
        await lister(patient, zone);
      } catch (e) {
        annoncer(messageClair(e), 'erreur');
      }
    });
    ligne.append(bouton);
    return ligne;
  })));
}

// ---------- navigation ----------

async function afficher() {
  const [page, detail] = location.hash.slice(1).split('/');
  try {
    if (!medecins.length) [medecins, specialites] = await Promise.all([api.medecins(), api.specialites()]);
    if (page !== 'mes-rendez-vous') await chargerJours(joursOuverts(JOURS), !page || page === 'accueil');
    if (page === 'reserver' && detail === 'coordonnees') etapeCoordonnees();
    else if (page === 'reserver' && detail) await etapeCreneau(detail);
    else if (page === 'reserver') etapeSpecialite();
    else if (page === 'mes-rendez-vous') mesRendezVous();
    else accueil();
  } catch (e) {
    contenu.replaceChildren(el('p', { class: 'vide' }, messageClair(e)));
  }
  window.scrollTo(0, 0);
}

window.addEventListener('hashchange', afficher);
afficher();
