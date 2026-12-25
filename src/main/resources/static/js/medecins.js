// Annuaire des medecins, ranges par specialite.
import { api } from './api.js';
import { el, nomSpecialite, couleur, messageClair, annoncer, afficherErreurs, champ } from './outils.js';

let racine;
let medecins = [];
let specialites = [];
let edition = null; // null, 'nouveau', 'specialite' ou le medecin a modifier

export async function pageMedecins(cible) {
  racine = cible;
  edition = null;
  await charger();
}

async function charger() {
  try {
    [medecins, specialites] = await Promise.all([api.medecins(), api.specialites()]);
    dessiner();
  } catch (e) {
    racine.replaceChildren(el('p', { class: 'vide' }, messageClair(e)));
  }
}

function ouvrir(quoi) {
  edition = quoi;
  dessiner();
  racine.querySelector('.panneau input')?.focus();
}

function dessiner() {
  racine.replaceChildren(el('div', { class: `annuaire${edition ? ' avec-panneau' : ''}` },
    el('div', { class: 'liste' },
      el('div', { class: 'titre' }, el('h1', {}, 'Médecins'),
        el('div', { class: 'actions' },
          el('button', { type: 'button', class: 'bouton', onclick: () => ouvrir('specialite') }, 'Ajouter une spécialité'),
          el('button', { type: 'button', class: 'bouton plein', onclick: () => ouvrir('nouveau') }, 'Ajouter un médecin'))),
      specialites.map(groupe)),
    edition ? el('aside', { class: 'panneau', 'aria-label': 'Fiche' },
      el('button', { type: 'button', class: 'fermer', 'aria-label': 'Fermer', onclick: () => ouvrir(null) }, '×'),
      ...(edition === 'specialite' ? formSpecialite() : formMedecin())) : null));
}

function groupe(s) {
  const liste = medecins.filter((m) => m.specialite.id === s.id);
  return el('section', { class: 'groupe' },
    el('h2', {}, el('i', { class: `pastille ${couleur(s.code)}`, 'aria-hidden': 'true' }), nomSpecialite(s)),
    liste.length
      ? el('ul', {}, liste.map((m) => el('li', {},
        el('b', {}, `Dr ${m.prenom} ${m.nom}`),
        el('span', {}, m.email),
        el('span', {}, m.telephone || 'Pas de téléphone'),
        el('button', { type: 'button', class: 'lien', 'aria-label': `Modifier Dr ${m.prenom} ${m.nom}`, onclick: () => ouvrir(m) }, 'Modifier'))))
      : el('p', { class: 'rien' }, 'Aucun médecin dans cette spécialité.'));
}

function formMedecin() {
  const m = edition === 'nouveau' ? null : edition;
  const form = el('form', { novalidate: true }, el('p', { class: 'erreur-form', role: 'alert' }),
    el('div', { class: 'deux' },
      champ('Prénom', el('input', { name: 'prenom', value: m?.prenom || '', maxlength: 60 })),
      champ('Nom', el('input', { name: 'nom', value: m?.nom || '', maxlength: 60 }))),
    champ('Spécialité', el('select', { name: 'specialiteId' }, specialites.map((s) => el('option', { value: s.id, selected: s.id === m?.specialite.id }, nomSpecialite(s))))),
    champ('Email', el('input', { name: 'email', type: 'email', value: m?.email || '', maxlength: 120 })),
    champ('Téléphone', el('input', { name: 'telephone', type: 'tel', value: m?.telephone || '', placeholder: '0612345678' }), 'Facultatif'),
    el('button', { class: 'bouton plein large' }, m ? 'Enregistrer' : 'Ajouter le médecin'),
    m ? el('button', { type: 'button', class: 'bouton danger large', onclick: () => supprimer(m, form) }, 'Supprimer ce médecin') : null);
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const f = form.elements;
    const corps = {
      prenom: f.prenom.value.trim(), nom: f.nom.value.trim(), email: f.email.value.trim(),
      telephone: f.telephone.value.trim() || null, specialiteId: Number(f.specialiteId.value),
    };
    try {
      await (m ? api.modifierMedecin(m.id, corps) : api.creerMedecin(corps));
      edition = null;
      await charger();
      annoncer(m ? 'Fiche enregistrée' : `Dr ${corps.prenom} ${corps.nom} ajouté`);
    } catch (err) {
      afficherErreurs(form, err);
    }
  });
  return [el('h2', {}, m ? `Dr ${m.prenom} ${m.nom}` : 'Nouveau médecin'), form];
}

async function supprimer(m, form) {
  try {
    await api.supprimerMedecin(m.id);
    edition = null;
    await charger();
    annoncer(`Dr ${m.prenom} ${m.nom} supprimé`);
  } catch (err) {
    afficherErreurs(form, err);
  }
}

function formSpecialite() {
  const form = el('form', { novalidate: true }, el('p', { class: 'erreur-form', role: 'alert' }),
    champ('Nom', el('input', { name: 'libelle', maxlength: 80, placeholder: 'Neurologie' })),
    champ('Code', el('input', { name: 'code', maxlength: 10, placeholder: 'NEURO' }), '2 à 10 lettres'),
    el('button', { class: 'bouton plein large' }, 'Ajouter la spécialité'));
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const corps = { libelle: form.elements.libelle.value.trim(), code: form.elements.code.value.trim().toUpperCase() };
    try {
      await api.creerSpecialite(corps);
      edition = null;
      await charger();
      annoncer(`Spécialité ${corps.libelle} ajoutée`);
    } catch (err) {
      afficherErreurs(form, err);
    }
  });
  return [el('h2', {}, 'Nouvelle spécialité'), form];
}
