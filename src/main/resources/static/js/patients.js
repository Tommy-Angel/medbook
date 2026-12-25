// Fichier des patients : recherche, fiche, historique des rendez-vous.
import { api } from './api.js';
import {
  el, iso, depuisIso, dateCourte, heure, minutes, messageClair, annoncer, afficherErreurs, champ,
} from './outils.js';

const STATUTS = { PLANIFIE: 'Prévu', TERMINE: 'Terminé', ANNULE: 'Annulé' };
let racine;
let patients = [];
let choisi = null; // null, 'nouveau' ou le patient ouvert
let historique = [];
let recherche = '';

export async function pagePatients(cible) {
  racine = cible;
  choisi = location.hash === '#patients/nouveau' ? 'nouveau' : null;
  recherche = '';
  racine.replaceChildren(el('div', { class: 'annuaire' },
    el('div', { class: 'liste' },
      el('div', { class: 'titre' }, el('h1', {}, 'Patients'),
        el('div', { class: 'actions' },
          el('input', { type: 'search', 'aria-label': 'Rechercher un patient', placeholder: 'Nom, prénom ou CIN', oninput: chercher }),
          el('button', { type: 'button', class: 'bouton plein', onclick: () => ouvrir('nouveau') }, 'Ajouter un patient'))),
      el('div', { class: 'resultats' })),
    el('aside', { class: 'panneau', 'aria-label': 'Fiche patient', hidden: true })));
  await charger();
  if (choisi) fiche();
}

let attente;
function chercher(e) {
  recherche = e.target.value.trim();
  clearTimeout(attente);
  attente = setTimeout(charger, 180);
}

async function charger() {
  const zone = racine.querySelector('.resultats');
  try {
    patients = await api.patients(recherche);
  } catch (e) {
    zone.replaceChildren(el('p', { class: 'vide' }, messageClair(e)));
    return;
  }
  if (!patients.length) {
    zone.replaceChildren(el('p', { class: 'vide' }, recherche ? `Aucun patient pour « ${recherche} ».` : "Aucun patient pour l'instant. Ajoutez le premier."));
    return;
  }
  zone.replaceChildren(el('table', {},
    el('thead', {}, el('tr', {}, ['Patient', 'CIN', 'Né(e) le', 'Téléphone', 'Email'].map((t) => el('th', { scope: 'col' }, t)))),
    el('tbody', {}, patients.map((p) => el('tr', { class: choisi?.id === p.id ? 'actif' : null, onclick: () => ouvrir(p) },
      el('td', {}, el('button', { type: 'button', class: 'nom' }, `${p.prenom} ${p.nom}`)),
      el('td', {}, p.cin), el('td', {}, dateCourte(depuisIso(p.dateNaissance))), el('td', {}, p.telephone || ''), el('td', {}, p.email))))));
}

async function ouvrir(p) {
  choisi = p;
  historique = p && p !== 'nouveau' ? await api.rendezVous({ patientId: p.id }).catch(() => []) : [];
  fiche();
  await charger();
}

function fiche() {
  const zone = racine.querySelector('.panneau');
  racine.firstElementChild.classList.toggle('avec-panneau', Boolean(choisi));
  zone.hidden = !choisi;
  if (!choisi) return;
  const p = choisi === 'nouveau' ? null : choisi;
  zone.replaceChildren(
    el('button', { type: 'button', class: 'fermer', 'aria-label': 'Fermer', onclick: () => ouvrir(null) }, '×'),
    el('h2', {}, p ? `${p.prenom} ${p.nom}` : 'Nouveau patient'),
    p ? rendezVous() : '', formulaire(p));
}

function rendezVous() {
  if (!historique.length) return el('p', { class: 'rien' }, 'Aucun rendez-vous.');
  return el('ul', { class: 'historique' }, [...historique].reverse().map((r) => el('li', { class: r.statut.toLowerCase() },
    el('b', {}, `${dateCourte(depuisIso(r.dateHeure.slice(0, 10)))}, ${heure(minutes(r.dateHeure))}`),
    el('span', {}, r.medecin), el('small', {}, r.statut === 'ANNULE' ? `Annulé : ${r.motifAnnulation}` : STATUTS[r.statut]))));
}

function formulaire(p) {
  const form = el('form', { novalidate: true }, el('p', { class: 'erreur-form', role: 'alert' }),
    el('div', { class: 'deux' },
      champ('Prénom', el('input', { name: 'prenom', value: p?.prenom || '', maxlength: 60 })),
      champ('Nom', el('input', { name: 'nom', value: p?.nom || '', maxlength: 60 }))),
    el('div', { class: 'deux' },
      champ('CIN', el('input', { name: 'cin', value: p?.cin || '', placeholder: 'CD123456' })),
      champ('Date de naissance', el('input', { name: 'dateNaissance', type: 'date', max: iso(new Date()), value: p?.dateNaissance || '' }))),
    champ('Email', el('input', { name: 'email', type: 'email', value: p?.email || '', maxlength: 120 })),
    champ('Téléphone', el('input', { name: 'telephone', type: 'tel', value: p?.telephone || '', placeholder: '0612345678' }), 'Facultatif'),
    el('button', { class: 'bouton plein large' }, p ? 'Enregistrer' : 'Ajouter le patient'),
    p ? el('button', { type: 'button', class: 'bouton danger large', onclick: () => supprimer(p, form) }, 'Supprimer ce patient') : null);
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const f = form.elements;
    const corps = {
      prenom: f.prenom.value.trim(), nom: f.nom.value.trim(), cin: f.cin.value.trim().toUpperCase(),
      email: f.email.value.trim(), telephone: f.telephone.value.trim() || null, dateNaissance: f.dateNaissance.value || null,
    };
    try {
      await (p ? api.modifierPatient(p.id, corps) : api.creerPatient(corps));
      annoncer(p ? 'Fiche enregistrée' : `${corps.prenom} ${corps.nom} ajouté`);
      await ouvrir(null);
    } catch (err) {
      afficherErreurs(form, err);
    }
  });
  return form;
}

async function supprimer(p, form) {
  try {
    await api.supprimerPatient(p.id);
    annoncer(`${p.prenom} ${p.nom} supprimé`);
    await ouvrir(null);
  } catch (err) {
    afficherErreurs(form, err);
  }
}
