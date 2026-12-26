// Petites fonctions partagees : creation d'elements, dates, couleurs des specialites, messages.

/** Cree un element. Le texte passe toujours par textContent, jamais par innerHTML. */
export function el(balise, attributs = {}, ...enfants) {
  const n = document.createElement(balise);
  Object.entries(attributs).forEach(([cle, v]) => {
    if (v === null || v === undefined || v === false) return;
    if (cle.startsWith('on')) n.addEventListener(cle.slice(2), v);
    else if (cle === 'style') Object.entries(v).forEach(([p, x]) => n.style.setProperty(p, x));
    else if (cle === 'value') n.value = v;
    else n.setAttribute(cle, v === true ? '' : v);
  });
  n.append(...enfants.flat().filter((e) => e !== null && e !== undefined && e !== false));
  return n;
}

export const OUVERTURE = 8 * 60;
export const FERMETURE = 18 * 60;
export const PAS = 15;

const deux = (n) => String(n).padStart(2, '0');

export const iso = (d) => `${d.getFullYear()}-${deux(d.getMonth() + 1)}-${deux(d.getDate())}`;
export const depuisIso = (s) => new Date(`${s}T00:00:00`);
export const plusJours = (d, n) => new Date(d.getFullYear(), d.getMonth(), d.getDate() + n);
export const heure = (minutes) => `${deux(Math.floor(minutes / 60))}:${deux(minutes % 60)}`;
/** Minutes depuis minuit a partir d'une date ISO renvoyee par l'API. */
export const minutes = (dateHeure) => Number(dateHeure.slice(11, 13)) * 60 + Number(dateHeure.slice(14, 16));

const majuscule = (s) => s.charAt(0).toUpperCase() + s.slice(1);
export const jourLong = (d) => majuscule(d.toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' }));
export const jourCourt = (d) => majuscule(d.toLocaleDateString('fr-FR', { weekday: 'short' }).replace('.', ''));
export const dateCourte = (d) => d.toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' });

export function duree(min) {
  const h = Math.floor(min / 60);
  const m = min % 60;
  if (!h) return `${m} min`;
  return m ? `${h} h ${deux(m)}` : `${h} h`;
}

const SPECIALITES = {
  GEN: { nom: 'Médecine générale', email: 'cobalt' },
  CARDIO: { nom: 'Cardiologie', email: 'grenade' },
  DERMA: { nom: 'Dermatologie', email: 'cuivre' },
  PEDIA: { nom: 'Pédiatrie', email: 'safran' },
  OPHTA: { nom: 'Ophtalmologie', email: 'turquoise' },
};
const EMAUX = ['manganese', 'turquoise', 'cuivre', 'grenade', 'safran'];

export const nomSpecialite = (s) => SPECIALITES[s.code]?.nom || s.libelle;

/** Chaque specialite a sa couleur d'email, comme sur la poterie de Fes. */
export function couleur(code) {
  if (SPECIALITES[code]) return SPECIALITES[code].email;
  const somme = [...code].reduce((t, c) => t + c.charCodeAt(0), 0);
  return EMAUX[somme % EMAUX.length];
}

/** Messages du serveur (sans accents) reformules pour l'ecran. */
export function messageClair(erreur) {
  const m = erreur.message || '';
  return m
    .replace('Le medecin a deja', 'Le médecin a déjà')
    .replace('Le patient a deja', 'Le patient a déjà')
    .replace(/ a (\d\d:\d\d)$/, ' à $1')
    .replace("Hors horaires d'ouverture (08:00 - 18:00)", 'Le cabinet est ouvert de 08:00 à 18:00')
    .replace('Le cabinet est ferme le SUNDAY', 'Le cabinet est fermé le dimanche')
    .replace('Impossible de reserver un creneau passe', 'Ce créneau est déjà passé')
    .replace('Un rendez-vous futur ne peut pas etre marque termine', "Ce rendez-vous n'a pas encore eu lieu");
}

export function annoncer(texte, type = 'ok') {
  const zone = document.getElementById('annonces');
  const n = el('p', { class: `annonce ${type}` }, texte);
  zone.replaceChildren(n);
  setTimeout(() => n.remove(), type === 'erreur' ? 7000 : 4000);
}

/** Affiche l'erreur sous chaque champ si le serveur donne le detail, sinon en haut du formulaire. */
export function afficherErreurs(form, erreur) {
  form.querySelectorAll('.erreur-champ').forEach((n) => n.remove());
  form.querySelectorAll('[aria-invalid]').forEach((n) => n.removeAttribute('aria-invalid'));
  const boite = form.querySelector('.erreur-form');
  boite.textContent = '';
  if (!erreur) return;
  let place = 0;
  Object.entries(erreur.details || {}).forEach(([champ, texte]) => {
    const entree = form.elements[champ];
    if (!entree) return;
    const id = `err-${champ}`;
    entree.setAttribute('aria-invalid', 'true');
    entree.setAttribute('aria-describedby', id);
    entree.closest('.champ').append(el('p', { class: 'erreur-champ', id }, texte));
    place += 1;
  });
  if (!place) boite.textContent = messageClair(erreur);
}

export function champ(libelle, controle, aide) {
  return el('label', { class: 'champ' }, el('span', {}, libelle), controle, aide ? el('small', {}, aide) : null);
}
