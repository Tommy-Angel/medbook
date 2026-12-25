// Appels a l'API REST de MedBook. Une erreur HTTP devient une ErreurApi avec le message du serveur.

export class ErreurApi extends Error {
  constructor(status, corps) {
    super(corps?.message || `Erreur ${status}`);
    this.status = status;
    this.details = corps?.details || null;
  }
}

async function appel(methode, url, corps) {
  let reponse;
  try {
    reponse = await fetch(url, {
      method: methode,
      headers: corps ? { 'Content-Type': 'application/json' } : {},
      body: corps ? JSON.stringify(corps) : undefined,
    });
  } catch {
    throw new ErreurApi(0, { message: "Le serveur ne répond pas. Vérifiez que l'API est démarrée." });
  }
  if (reponse.status === 204) return null;
  const json = await reponse.json().catch(() => null);
  if (!reponse.ok) throw new ErreurApi(reponse.status, json);
  return json;
}

function requete(params) {
  const q = new URLSearchParams();
  Object.entries(params).forEach(([cle, valeur]) => {
    if (valeur !== undefined && valeur !== null && valeur !== '') q.set(cle, valeur);
  });
  const texte = q.toString();
  return texte ? `?${texte}` : '';
}

export const api = {
  specialites: () => appel('GET', '/api/specialites'),
  creerSpecialite: (s) => appel('POST', '/api/specialites', s),

  medecins: (filtres = {}) => appel('GET', `/api/medecins${requete(filtres)}`),
  creerMedecin: (m) => appel('POST', '/api/medecins', m),
  modifierMedecin: (id, m) => appel('PUT', `/api/medecins/${id}`, m),
  supprimerMedecin: (id) => appel('DELETE', `/api/medecins/${id}`),

  patients: (q) => appel('GET', `/api/patients${requete({ q })}`),
  creerPatient: (p) => appel('POST', '/api/patients', p),
  modifierPatient: (id, p) => appel('PUT', `/api/patients/${id}`, p),
  supprimerPatient: (id) => appel('DELETE', `/api/patients/${id}`),

  rendezVous: (filtres) => appel('GET', `/api/rendez-vous${requete(filtres)}`),
  reserver: (r) => appel('POST', '/api/rendez-vous', r),
  reporter: (id, nouvelleDateHeure) => appel('PATCH', `/api/rendez-vous/${id}/report`, { nouvelleDateHeure }),
  annuler: (id, motif) => appel('PATCH', `/api/rendez-vous/${id}/annulation`, { motif }),
  terminer: (id) => appel('PATCH', `/api/rendez-vous/${id}/terminer`),
};
