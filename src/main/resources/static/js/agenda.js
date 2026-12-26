// Agenda du jour : une ligne par medecin, de 8 h a 18 h.
// Clic sur un espace libre = reserver. Glisser un rendez-vous = le reporter.
import { api } from './api.js';
import {
  el, OUVERTURE, FERMETURE, PAS, iso, depuisIso, plusJours, heure, minutes, jourLong, jourCourt, duree,
  nomSpecialite, couleur, messageClair, annoncer, afficherErreurs, champ,
} from './outils.js';

const TOTAL = FERMETURE - OUVERTURE;
const COLONNES = TOTAL / PAS;
const pct = (min) => `${((min - OUVERTURE) / TOTAL) * 100}%`;
const largeur = (min) => `${(min / TOTAL) * 100}%`;
const DUREES = [15, 30, 45, 60, 90, 120];

const etat = {
  jour: prochainJourOuvert(new Date()),
  medecins: [],
  rdv: [],
  semaine: {},
  specialite: '',
  duree: 30,
  panneau: null,
};
let racine;

function prochainJourOuvert(d) {
  const jour = new Date(d.getFullYear(), d.getMonth(), d.getDate());
  if (d.getHours() >= 18) jour.setDate(jour.getDate() + 1);
  if (jour.getDay() === 0) jour.setDate(jour.getDate() + 1);
  return jour;
}

const occupe = (r) => r.statut !== 'ANNULE';
const visibles = () => etat.medecins.filter((m) => !etat.specialite || m.specialite.code === etat.specialite);
const rdvDe = (id) => etat.rdv.filter((r) => r.medecinId === id && occupe(r));

function conflit(medecinId, debut, min, ignorer) {
  return rdvDe(medecinId).find((r) => r.id !== ignorer && r.statut === 'PLANIFIE'
    && debut < minutes(r.fin) && minutes(r.dateHeure) < debut + min);
}

export async function pageAgenda(cible) {
  racine = cible;
  etat.panneau = null;
  try {
    etat.medecins = trier(await api.medecins());
    await charger();
  } catch (e) {
    racine.replaceChildren(el('p', { class: 'vide' }, messageClair(e)));
  }
}

function trier(medecins) {
  return [...medecins].sort((a, b) => nomSpecialite(a.specialite).localeCompare(nomSpecialite(b.specialite), 'fr')
    || a.nom.localeCompare(b.nom, 'fr'));
}

/** Toutes les 5 secondes, l'agenda reprend les reservations faites ailleurs, par exemple sur le site des patients. */
setInterval(async () => {
  if (!racine?.isConnected || !racine.classList.contains('page-agenda') || document.hidden || etat.panneau
    || document.body.classList.contains('glisse')) return;
  const date = iso(etat.jour);
  const liste = await api.rendezVous({ date }).catch(() => null);
  if (!liste || etat.panneau || date !== iso(etat.jour) || JSON.stringify(liste) === JSON.stringify(etat.rdv)) return;
  const connus = new Set(etat.rdv.map((r) => r.id));
  const ajouts = liste.filter((r) => !connus.has(r.id) && occupe(r));
  await charger();
  ajouts.forEach((r) => racine.querySelector(`.rdv[data-id="${r.id}"]`)?.classList.add('nouveau'));
  if (ajouts.length) annoncer(`Nouveau rendez-vous : ${ajouts[0].patient}, ${heure(minutes(ajouts[0].dateHeure))}`);
}, 5000);

async function charger() {
  const lundi = plusJours(etat.jour, -((etat.jour.getDay() + 6) % 7));
  const jours = Array.from({ length: 6 }, (_, i) => iso(plusJours(lundi, i)));
  const listes = await Promise.all(jours.map((date) => api.rendezVous({ date })));
  etat.semaine = Object.fromEntries(jours.map((j, i) => [j, listes[i].filter(occupe).length]));
  const i = jours.indexOf(iso(etat.jour));
  etat.rdv = i >= 0 ? listes[i] : [];
  dessiner();
}

async function allerAu(jour) {
  etat.jour = jour.getDay() === 0 ? plusJours(jour, 1) : jour;
  if (etat.panneau?.type === 'detail') etat.panneau = null;
  await charger().catch((e) => annoncer(messageClair(e), 'erreur'));
}

// ---------- dessin de la page ----------

function dessiner() {
  const avecPanneau = etat.panneau !== null;
  racine.replaceChildren(
    el('div', { class: `agenda${avecPanneau ? ' avec-panneau' : ''}` },
      el('div', { class: 'journee' }, entete(), tableau()),
      avecPanneau ? el('aside', { class: 'panneau', 'aria-label': 'Rendez-vous' }) : null),
  );
  if (avecPanneau) dessinerPanneau();
}

function entete() {
  const liste = etat.rdv.filter(occupe);
  const occupees = liste.reduce((t, r) => t + r.dureeMinutes, 0);
  const capacite = etat.medecins.length * TOTAL;
  const libre = Math.max(0, capacite - occupees);
  const lundi = plusJours(etat.jour, -((etat.jour.getDay() + 6) % 7));

  return el('div', { class: 'entete' },
    el('div', { class: 'date' },
      el('h1', {}, jourLong(etat.jour)),
      el('div', { class: 'semaine', role: 'group', 'aria-label': 'Choisir un jour' },
        el('button', { type: 'button', class: 'fleche', 'aria-label': 'Semaine précédente', onclick: () => allerAu(plusJours(etat.jour, -7)) }, fleche('M9 2L3 8l6 6')),
        Array.from({ length: 6 }, (_, i) => {
          const d = plusJours(lundi, i);
          const n = etat.semaine[iso(d)] || 0;
          return el('button', {
            type: 'button', class: `jour${iso(d) === iso(new Date()) ? ' aujourdhui' : ''}`,
            'aria-pressed': String(iso(d) === iso(etat.jour)), 'aria-label': `${jourLong(d)}, ${n} rendez-vous`,
            onclick: () => allerAu(d),
          }, el('span', {}, jourCourt(d)), el('b', {}, String(d.getDate())), el('small', {}, String(n)));
        }),
        el('button', { type: 'button', class: 'fleche', 'aria-label': 'Semaine suivante', onclick: () => allerAu(plusJours(etat.jour, 7)) }, fleche('M3 2l6 6-6 6')),
        el('button', { type: 'button', class: 'retour', onclick: () => allerAu(prochainJourOuvert(new Date())) }, "Aujourd'hui"))),
    el('div', { class: 'frise-ligne' },
      el('p', { class: 'resume' }, el('b', {}, String(liste.length)), ' rendez-vous', el('br'), `${duree(libre)} encore libres`),
      frise()));
}

function fleche(d) {
  const ns = 'http://www.w3.org/2000/svg';
  const s = document.createElementNS(ns, 'svg');
  s.setAttribute('viewBox', '0 0 12 16');
  s.setAttribute('aria-hidden', 'true');
  const p = document.createElementNS(ns, 'path');
  p.setAttribute('d', d);
  s.append(p);
  return s;
}

/**
 * La frise de zellige : une colonne par quart d'heure. Une etoile s'allume, dans la couleur de la
 * specialite, pour chaque medecin occupe a ce moment. Elle est alignee sur les heures du tableau.
 */
function frise() {
  const RANGS = 4;
  const T = 24;
  const ns = 'http://www.w3.org/2000/svg';
  const svg = document.createElementNS(ns, 'svg');
  svg.setAttribute('class', 'frise');
  svg.setAttribute('viewBox', `0 0 ${COLONNES * T} ${RANGS * T}`);
  svg.setAttribute('role', 'img');
  svg.setAttribute('aria-label', "Occupation du cabinet par quart d'heure, de 8 h à 18 h");
  // croix entre les etoiles, comme sur un vrai mur de zellige
  for (let c = 1; c < COLONNES; c += 1) {
    for (let r = 1; r < RANGS; r += 1) {
      const croix = document.createElementNS(ns, 'path');
      croix.setAttribute('d', `M${c * T} ${r * T - 7}l2.6 4.4 4.4 2.6-4.4 2.6-2.6 4.4-2.6-4.4-4.4-2.6 4.4-2.6z`);
      croix.setAttribute('class', 'croix');
      svg.append(croix);
    }
  }
  for (let c = 0; c < COLONNES; c += 1) {
    const t = OUVERTURE + c * PAS;
    const pris = etat.medecins
      .filter((m) => rdvDe(m.id).some((r) => minutes(r.dateHeure) <= t && t < minutes(r.fin)))
      .map((m) => couleur(m.specialite.code));
    for (let r = 0; r < RANGS; r += 1) {
      const p = document.createElementNS(ns, 'path');
      const email = pris[RANGS - 1 - r];
      p.setAttribute('d', etoile(c * T + T / 2, r * T + T / 2, T / 2));
      p.setAttribute('class', email ? `email ${email}` : 'email nu');
      svg.append(p);
    }
  }
  return svg;
}

/** Etoile a huit branches (khatam) : deux carres superposes. */
function etoile(x, y, rayon) {
  const creux = rayon * 0.765;
  const points = Array.from({ length: 16 }, (_, i) => {
    const a = (Math.PI / 8) * i;
    const d = i % 2 ? creux : rayon;
    return `${(x + d * Math.cos(a)).toFixed(2)} ${(y + d * Math.sin(a)).toFixed(2)}`;
  });
  return `M${points.join('L')}Z`;
}

function tableau() {
  if (!etat.medecins.length) {
    return el('div', { class: 'vide' }, el('p', {}, "Aucun médecin pour l'instant."),
      el('a', { class: 'bouton plein', href: '#medecins' }, 'Ajouter un médecin'));
  }
  const heures = Array.from({ length: TOTAL / 60 }, (_, i) => OUVERTURE + i * 60);
  const specialites = [...new Map(etat.medecins.map((m) => [m.specialite.code, m.specialite])).values()];
  return el('div', { class: 'tableau' },
    el('div', { class: 'heures' },
      el('label', { class: 'filtre' },
        el('span', { class: 'invisible' }, 'Filtrer par spécialité'),
        el('select', { onchange: (e) => { etat.specialite = e.target.value; dessiner(); } },
          el('option', { value: '' }, 'Toutes les spécialités'),
          specialites.map((s) => el('option', { value: s.code, selected: s.code === etat.specialite }, nomSpecialite(s))))),
      el('div', { class: 'echelle', 'aria-hidden': 'true' },
        heures.map((h) => el('span', { style: { left: pct(h) } }, `${h / 60} h`)))),
    visibles().map(ligne));
}

function ligne(m) {
  const email = couleur(m.specialite.code);
  const piste = el('div', { class: 'piste', 'data-medecin': m.id });
  rdvDe(m.id).forEach((r) => piste.append(bloc(r, email)));

  const maintenant = new Date();
  if (iso(maintenant) === iso(etat.jour)) {
    const t = maintenant.getHours() * 60 + maintenant.getMinutes();
    if (t > OUVERTURE && t < FERMETURE) {
      piste.prepend(el('div', { class: 'passe', style: { width: pct(t) } }));
      piste.append(el('div', { class: 'maintenant', style: { left: pct(t) } }));
    }
  }
  const p = etat.panneau;
  if (p?.type === 'reservation' && Number(p.medecinId) === m.id && p.debut !== null) {
    piste.append(el('div', {
      class: `choix${conflit(m.id, p.debut, p.duree) ? ' pris' : ''}`,
      style: { left: pct(p.debut), width: largeur(p.duree) },
    }, heure(p.debut)));
  }
  survoler(piste, m);
  return el('div', { class: 'ligne' },
    el('div', { class: 'medecin' },
      el('i', { class: `pastille ${email}`, 'aria-hidden': 'true' }),
      el('div', {}, el('b', {}, `Dr ${m.prenom} ${m.nom}`), el('span', {}, nomSpecialite(m.specialite)))),
    piste);
}

function bloc(r, email) {
  const debut = minutes(r.dateHeure);
  const b = el('button', {
    type: 'button',
    class: `rdv ${email}${r.statut === 'TERMINE' ? ' termine' : ''}`,
    'data-id': r.id,
    title: `${heure(debut)} à ${heure(minutes(r.fin))}, ${r.patient}`,
    'aria-label': `${heure(debut)}, ${r.patient}, ${r.medecin}${r.statut === 'TERMINE' ? ', terminé' : ''}`,
    style: { left: pct(debut), width: largeur(r.dureeMinutes) },
  }, el('b', {}, r.patient), el('b', { class: 'prenom' }, r.patient.split(' ')[0]),
  el('b', { class: 'initiales' }, r.patient.split(' ').map((x) => x[0]).join('').slice(0, 2)), el('span', {}, heure(debut)));
  if (r.statut === 'PLANIFIE') glisser(b, r);
  b.addEventListener('click', () => {
    if (b.dataset.deplace) return;
    ouvrirDetail(r);
  });
  return b;
}

// ---------- souris : apercu du creneau et reservation ----------

function minuteSous(piste, x) {
  const { left, width } = piste.getBoundingClientRect();
  const brut = OUVERTURE + ((x - left) / width) * TOTAL;
  return Math.max(OUVERTURE, Math.min(FERMETURE - PAS, Math.floor(brut / PAS) * PAS));
}

function survoler(piste, m) {
  const fantome = el('div', { class: 'fantome', hidden: true });
  piste.append(fantome);
  piste.addEventListener('pointermove', (e) => {
    if (e.pointerType === 'touch' || e.target.closest('.rdv') || document.body.classList.contains('glisse')) {
      fantome.hidden = true;
      return;
    }
    const t = Math.min(minuteSous(piste, e.clientX), FERMETURE - etat.duree);
    fantome.hidden = false;
    fantome.style.left = pct(t);
    fantome.style.width = largeur(etat.duree);
    fantome.textContent = heure(t);
    fantome.classList.toggle('pris', Boolean(conflit(m.id, t, etat.duree)));
  });
  piste.addEventListener('pointerleave', () => { fantome.hidden = true; });
  piste.addEventListener('click', (e) => {
    if (e.target.closest('.rdv')) return;
    ouvrirReservation({ medecinId: m.id, debut: Math.min(minuteSous(piste, e.clientX), FERMETURE - etat.duree) });
  });
}

// ---------- glisser pour reporter ----------

function glisser(b, r) {
  b.addEventListener('pointerdown', (e) => {
    if (e.button !== 0 || e.pointerType === 'touch') return;
    const piste = b.parentElement;
    const depart = minutes(r.dateHeure);
    const origine = e.clientX;
    let cible = depart;

    const bouger = (ev) => {
      const delta = ((ev.clientX - origine) / piste.getBoundingClientRect().width) * TOTAL;
      if (!b.dataset.deplace && Math.abs(ev.clientX - origine) < 5) return;
      b.dataset.deplace = '1';
      document.body.classList.add('glisse');
      cible = Math.max(OUVERTURE, Math.min(FERMETURE - r.dureeMinutes, Math.round((depart + delta) / PAS) * PAS));
      b.classList.add('en-main');
      b.style.left = pct(cible);
      b.querySelector('span').textContent = heure(cible);
      b.classList.toggle('pris', Boolean(conflit(r.medecinId, cible, r.dureeMinutes, r.id)));
    };
    const lacher = async () => {
      window.removeEventListener('pointermove', bouger);
      window.removeEventListener('pointerup', lacher);
      window.removeEventListener('pointercancel', lacher);
      document.body.classList.remove('glisse');
      if (!b.dataset.deplace) return;
      setTimeout(() => { delete b.dataset.deplace; }, 0);
      if (cible === depart) { dessiner(); return; }
      await reporter(r, `${iso(etat.jour)}T${heure(cible)}:00`);
    };
    window.addEventListener('pointermove', bouger);
    window.addEventListener('pointerup', lacher);
    window.addEventListener('pointercancel', lacher);
  });
}

async function reporter(r, dateHeure) {
  try {
    await api.reporter(r.id, dateHeure);
    annoncer(`Rendez-vous de ${r.patient} reporté à ${dateHeure.slice(11, 16)}`);
    etat.jour = depuisIso(dateHeure.slice(0, 10));
    if (etat.panneau?.type === 'detail') etat.panneau = null;
    await charger();
    return true;
  } catch (e) {
    dessiner();
    refuser(r.medecinId, minutes(dateHeure), r.dureeMinutes, r.id);
    annoncer(messageClair(e), 'erreur');
    return false;
  }
}

/** Fait clignoter le rendez-vous qui bloque, pour montrer pourquoi le serveur a refuse. */
function refuser(medecinId, debut, min, ignorer) {
  const gene = conflit(Number(medecinId), debut, min, ignorer);
  if (gene) racine.querySelector(`.rdv[data-id="${gene.id}"]`)?.classList.add('bloque');
}

// ---------- panneau de droite ----------

export function ouvrirReservation({ medecinId = null, debut = null }) {
  const garde = etat.panneau?.type === 'reservation' ? etat.panneau : {};
  etat.panneau = {
    type: 'reservation', patient: garde.patient || null, motif: garde.motif || '', duree: etat.duree,
    medecinId: medecinId ?? garde.medecinId ?? visibles()[0]?.id ?? null, debut: debut ?? garde.debut ?? null,
  };
  if (etat.panneau.debut === null && etat.panneau.medecinId) etat.panneau.debut = premierLibre(etat.panneau.medecinId);
  dessiner();
}

function premierLibre(medecinId) {
  const n = new Date();
  const mini = iso(n) === iso(etat.jour) ? n.getHours() * 60 + n.getMinutes() : 0;
  for (let t = OUVERTURE; t <= FERMETURE - etat.duree; t += PAS) {
    if (t > mini && !conflit(Number(medecinId), t, etat.duree)) return t;
  }
  return OUVERTURE;
}

function ouvrirDetail(r) {
  etat.panneau = { type: 'detail', rdv: r, action: null };
  dessiner();
  racine.querySelector('.panneau h2')?.focus();
}

function fermer() {
  etat.panneau = null;
  dessiner();
}

function dessinerPanneau() {
  const zone = racine.querySelector('.panneau');
  zone.replaceChildren(
    el('button', { type: 'button', class: 'fermer', 'aria-label': 'Fermer', onclick: fermer }, '×'),
    ...(etat.panneau.type === 'reservation' ? formulaireReservation() : detail()),
  );
}

function optionsHeures(medecinId, min, choisi, ignorer) {
  const options = [];
  for (let t = OUVERTURE; t <= FERMETURE - min; t += PAS) {
    const pris = conflit(Number(medecinId), t, min, ignorer);
    options.push(el('option', { value: t, selected: t === choisi }, pris ? `${heure(t)} (pris)` : heure(t)));
  }
  return options;
}

function formulaireReservation() {
  const p = etat.panneau;
  const form = el('form', { novalidate: true });
  const maj = () => { p.motif = form.elements.motif.value; dessiner(); };

  form.append(
    el('p', { class: 'erreur-form', role: 'alert' }),
    champPatient(p),
    champ('Médecin', el('select', { name: 'medecinId', onchange: (e) => { p.medecinId = e.target.value; maj(); } },
      etat.medecins.map((m) => el('option', { value: m.id, selected: m.id === Number(p.medecinId) }, `Dr ${m.prenom} ${m.nom}, ${nomSpecialite(m.specialite)}`)))),
    el('div', { class: 'deux' },
      champ('Jour', el('input', { type: 'date', name: 'jour', value: iso(etat.jour), min: iso(new Date()), required: true,
        onchange: async (e) => { if (e.target.value) { p.motif = form.elements.motif.value; await allerAu(depuisIso(e.target.value)); } } })),
      champ('Heure', el('select', { name: 'dateHeure', onchange: (e) => { p.debut = Number(e.target.value); maj(); } },
        optionsHeures(p.medecinId, p.duree, p.debut)))),
    el('fieldset', { class: 'durees' }, el('legend', {}, 'Durée'),
      DUREES.map((d) => el('label', {},
        el('input', { type: 'radio', name: 'duree', value: d, checked: d === p.duree,
          onchange: () => { p.duree = d; etat.duree = d; p.debut = Math.min(p.debut, FERMETURE - d); maj(); } }),
        el('span', {}, duree(d))))),
    champ('Motif', el('input', { name: 'motif', maxlength: 255, value: p.motif, placeholder: 'Contrôle, première visite…' })),
    el('button', { class: 'bouton plein large' }, `Réserver ${heure(p.debut)}`),
  );
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    if (!p.patient) {
      afficherErreurs(form, { message: 'Choisissez un patient avant de réserver.' });
      form.elements.recherche?.focus();
      return;
    }
    p.motif = form.elements.motif.value;
    const bouton = form.querySelector('.large');
    bouton.disabled = true;
    try {
      const cree = await api.reserver({
        medecinId: Number(p.medecinId), patientId: p.patient.id, dateHeure: `${iso(etat.jour)}T${heure(p.debut)}:00`,
        dureeMinutes: p.duree, motif: p.motif || null,
      });
      etat.panneau = null;
      await charger();
      racine.querySelector(`.rdv[data-id="${cree.id}"]`)?.classList.add('nouveau');
      annoncer(`Réservé : ${cree.patient}, ${heure(minutes(cree.dateHeure))} avec ${cree.medecin}`);
    } catch (err) {
      bouton.disabled = false;
      afficherErreurs(form, err);
      if (err.status === 409) refuser(p.medecinId, p.debut, p.duree);
    }
  });
  return [el('h2', { tabindex: '-1' }, 'Nouveau rendez-vous'), form];
}

function champPatient(p) {
  if (p.patient) {
    return el('div', { class: 'champ' }, el('span', {}, 'Patient'),
      el('div', { class: 'patient-choisi' },
        el('b', {}, `${p.patient.prenom} ${p.patient.nom}`), el('small', {}, p.patient.cin),
        el('button', { type: 'button', class: 'lien', onclick: () => { p.patient = null; dessiner(); } }, 'Changer')));
  }
  const liste = el('ul', { class: 'suggestions' });
  let attente;
  const chercher = async (q) => {
    const trouves = (await api.patients(q).catch(() => [])).slice(0, 5);
    liste.replaceChildren(...(trouves.length
      ? trouves.map((x) => el('li', {}, el('button', { type: 'button', onclick: () => { p.patient = x; dessiner(); } },
        el('b', {}, `${x.prenom} ${x.nom}`), el('small', {}, x.cin))))
      : [el('li', { class: 'rien' }, 'Aucun patient trouvé. ', el('a', { href: '#patients/nouveau' }, 'Ajouter un patient'))]));
  };
  const entree = el('input', {
    type: 'search', name: 'recherche', placeholder: 'Nom, prénom ou CIN', autocomplete: 'off',
    oninput: (e) => { clearTimeout(attente); attente = setTimeout(() => chercher(e.target.value.trim()), 180); },
  });
  chercher('');
  return el('div', { class: 'champ' }, el('label', { class: 'champ' }, el('span', {}, 'Patient'), entree), liste);
}

function detail() {
  const { rdv: r, action } = etat.panneau;
  const debut = minutes(r.dateHeure);
  const m = etat.medecins.find((x) => x.id === r.medecinId);
  const futur = new Date(r.dateHeure) > new Date();
  const choisir = (a) => { etat.panneau.action = a; dessiner(); };
  const blocs = [
    el('h2', { tabindex: '-1' }, r.patient),
    el('p', { class: 'quand' }, `${heure(debut)} à ${heure(minutes(r.fin))}`),
    el('dl', {},
      el('dt', {}, 'Jour'), el('dd', {}, jourLong(depuisIso(r.dateHeure.slice(0, 10)))),
      el('dt', {}, 'Médecin'), el('dd', {}, r.medecin),
      el('dt', {}, 'Spécialité'), el('dd', {}, m ? nomSpecialite(m.specialite) : r.specialite),
      el('dt', {}, 'Durée'), el('dd', {}, duree(r.dureeMinutes)),
      el('dt', {}, 'Motif'), el('dd', {}, r.motif || 'Non précisé')),
  ];
  if (r.statut === 'TERMINE') return [...blocs, el('p', { class: 'etat-fini' }, 'Consultation terminée')];
  if (action === 'annuler') return [...blocs, formAnnuler(r, choisir)];
  if (action === 'reporter') return [...blocs, formReporter(r, choisir)];
  return [...blocs, el('div', { class: 'actions' },
    futur ? null : el('button', { type: 'button', class: 'bouton plein', onclick: () => terminer(r) }, 'Marquer terminé'),
    el('button', { type: 'button', class: 'bouton', onclick: () => choisir('reporter') }, 'Reporter'),
    el('button', { type: 'button', class: 'bouton danger', onclick: () => choisir('annuler') }, 'Annuler le rendez-vous')),
  el('p', { class: 'astuce' }, "Vous pouvez aussi faire glisser le rendez-vous sur l'agenda pour changer l'heure.")];
}

async function terminer(r) {
  try {
    await api.terminer(r.id);
    etat.panneau = null;
    await charger();
    annoncer(`Consultation de ${r.patient} terminée`);
  } catch (e) {
    annoncer(messageClair(e), 'erreur');
  }
}

function formAnnuler(r, choisir) {
  const form = el('form', { novalidate: true, class: 'action' }, el('p', { class: 'erreur-form', role: 'alert' }),
    champ("Motif de l'annulation", el('input', { name: 'motif', required: true, maxlength: 255 }), 'Obligatoire. Le créneau sera de nouveau libre.'),
    el('div', { class: 'actions' }, el('button', { class: 'bouton danger plein' }, 'Annuler le rendez-vous'),
      el('button', { type: 'button', class: 'bouton', onclick: () => choisir(null) }, 'Garder')));
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const motif = form.elements.motif.value.trim();
    if (!motif) {
      afficherErreurs(form, { message: '', details: { motif: 'Écrivez le motif.' } });
      return;
    }
    try {
      await api.annuler(r.id, motif);
      etat.panneau = null;
      await charger();
      annoncer(`Rendez-vous de ${r.patient} annulé`);
    } catch (err) {
      afficherErreurs(form, err);
    }
  });
  return form;
}

function formReporter(r, choisir) {
  const form = el('form', { novalidate: true, class: 'action' }, el('p', { class: 'erreur-form', role: 'alert' }),
    el('div', { class: 'deux' },
      champ('Nouveau jour', el('input', { type: 'date', name: 'jour', value: r.dateHeure.slice(0, 10), min: iso(new Date()) })),
      champ('Nouvelle heure', el('select', { name: 'heure' }, optionsHeures(r.medecinId, r.dureeMinutes, minutes(r.dateHeure), r.id)))),
    el('div', { class: 'actions' }, el('button', { class: 'bouton plein' }, 'Reporter'),
      el('button', { type: 'button', class: 'bouton', onclick: () => choisir(null) }, 'Garder')));
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const { jour, heure: h } = form.elements;
    await reporter(r, `${jour.value}T${heure(Number(h.value))}:00`);
  });
  return form;
}

