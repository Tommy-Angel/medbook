// Point d'entree : choisit la page selon l'adresse (#agenda, #medecins, #patients).
import { pageAgenda, ouvrirReservation } from './agenda.js';
import { pageMedecins } from './medecins.js';
import { pagePatients } from './patients.js';

const PAGES = { agenda: pageAgenda, medecins: pageMedecins, patients: pagePatients };
const contenu = document.getElementById('contenu');

async function afficher() {
  const nom = location.hash.slice(1).split('/')[0];
  const page = PAGES[nom] ? nom : 'agenda';
  document.querySelectorAll('.barre nav a').forEach((a) => {
    if (a.getAttribute('href') === `#${page}`) a.setAttribute('aria-current', 'page');
    else a.removeAttribute('aria-current');
  });
  contenu.className = `page-${page}`;
  await PAGES[page](contenu);
}

document.getElementById('nouveau').addEventListener('click', async () => {
  if (!contenu.classList.contains('page-agenda')) {
    history.pushState(null, '', '#agenda');
    await afficher();
  }
  ouvrirReservation({});
});

window.addEventListener('hashchange', afficher);
afficher();
