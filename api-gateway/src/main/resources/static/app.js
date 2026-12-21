// Client web Smart Healthcare : toutes les requetes partent vers la Gateway (meme origine).

const $ = (sel) => document.querySelector(sel);
const esc = (s) => String(s ?? '').replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
const NOMS = { P001: 'Ahmed Ben Salah', P002: 'Fatma Trabelsi', P003: 'Mohamed Gharbi', P004: 'Sarra Jlassi' };

async function json(url, options = {}) {
  const r = await fetch(url, { headers: { 'Content-Type': 'application/json' }, ...options });
  if (!r.ok) throw new Error(r.status + ' ' + (await r.text()));
  return r.json();
}

// ------------------------------------------------------------------ onglets
document.querySelectorAll('.tab').forEach((b) => b.addEventListener('click', () => {
  document.querySelectorAll('.tab').forEach((x) => x.classList.toggle('active', x === b));
  document.querySelectorAll('.panel').forEach((p) => p.classList.toggle('active', p.id === b.dataset.tab));
  if (b.dataset.tab === 'dashboard') chargerPatients();
  if (b.dataset.tab === 'rdv') chargerPortail();
}));

// ================================================================== SURVEILLANCE (orchestrateur -> gRPC)
async function rafraichirMesures() {
  try {
    const d = await json('/api/telemetrie/mesures');
    $('#grpc-status').className = 'pill ' + (d.connecte ? 'on' : 'off');
    $('#grpc-status').textContent = d.connecte ? 'flux gRPC connecte' : 'telemetrie indisponible';
    $('#vitals').innerHTML = d.mesures.map((m) => `
      <div class="vital">
        <div class="who">${esc(m.patientId)} - ${esc(NOMS[m.patientId] || '')}
          ${m.chuteDetectee ? '<span class="risk CRITIQUE">CHUTE</span>' : ''}</div>
        <div class="nums">
          <div class="num ${m.frequenceCardiaque > 140 || m.frequenceCardiaque < 40 ? 'bad' : ''}"><b>${m.frequenceCardiaque}</b><span>bpm</span></div>
          <div class="num ${m.spo2 < 90 ? 'bad' : ''}"><b>${m.spo2}</b><span>% SpO2</span></div>
          <div class="num ${m.temperature > 39.5 ? 'bad' : ''}"><b>${m.temperature.toFixed(1)}</b><span>&deg;C</span></div>
        </div>
      </div>`).join('') || '<p class="muted">Aucune mesure recue (lancer le simulateur de capteurs).</p>';
  } catch (e) {
    $('#grpc-status').className = 'pill off';
    $('#grpc-status').textContent = 'orchestrateur indisponible';
  }
}

async function rafraichirWorkflows() {
  try {
    const liste = await json('/api/workflows');
    $('#workflows').innerHTML = liste.map(renderWorkflow).join('') ||
      '<p class="muted">Aucune alerte traitee pour le moment.</p>';
  } catch (e) { /* orchestrateur arrete */ }
}

function renderWorkflow(w) {
  const etapes = [1, 2, 3, 4, 5].map((n) => {
    const e = w.etapes.find((x) => x.numero === n);
    if (!e) return '<div class="step"><span class="muted">en attente...</span></div>';
    return `<div class="step ${e.succes ? '' : 'fail'}">
      <div class="proto p-${e.protocole}">${n}. ${e.protocole} ${e.succes ? '' : '&#10007;'}</div>
      <b>${esc(e.titre)}</b><p>${esc(e.detail)}</p></div>`;
  }).join('');
  const cnam = w.couvertCNAM == null ? '' : (w.couvertCNAM ? `CNAM ${w.tauxRemboursement} %` : 'non couvert CNAM');
  return `<div class="wf ${w.statut}">
    <div class="wf-head">
      <div><b>${esc(w.patientId)} - ${esc(NOMS[w.patientId] || '')}</b> &middot; ${esc(w.typeAlerte)}
        <span class="risk ${w.gravite === 'CRITIQUE' ? 'CRITIQUE' : 'ELEVE'}">${esc(w.gravite)}</span></div>
      <div class="muted">${esc(w.debut.replace('T', ' '))} &middot; source : ${esc(w.source)} &middot; ${esc(cnam)}
        ${w.ambulance ? '&middot; ambulance' : ''} &middot; <b>${esc(w.statut)}</b></div>
    </div>
    <div class="steps">${etapes}</div>
  </div>`;
}

$('#simuler').addEventListener('submit', async (ev) => {
  ev.preventDefault();
  const f = new FormData(ev.target);
  ev.submitter.disabled = true;
  try {
    await json('/api/workflows/simuler', { method: 'POST', body: JSON.stringify(Object.fromEntries(f)) });
    rafraichirWorkflows();
  } catch (e) { alert(e.message); } finally { ev.submitter.disabled = false; }
});

rafraichirMesures(); rafraichirWorkflows();
setInterval(rafraichirMesures, 2000);
setInterval(rafraichirWorkflows, 3000);

// ================================================================== DASHBOARD (GraphQL)
async function graphql(query, variables = {}) {
  $('#gql-query').textContent = query.trim() + (Object.keys(variables).length ? '\n\nvariables: ' + JSON.stringify(variables) : '');
  const r = await json('/graphql', { method: 'POST', body: JSON.stringify({ query, variables }) });
  if (r.errors) throw new Error(r.errors.map((e) => e.message).join(', '));
  return r.data;
}

let patientSel = null;

async function chargerPatients() {
  const f = Object.fromEntries(new FormData($('#filtres')));
  const vars = {};
  if (f.service) vars.service = f.service;
  if (f.niveauRisque) vars.niveauRisque = f.niveauRisque;
  if (f.pathologie) vars.pathologie = f.pathologie;
  const d = await graphql(`
    query Patients($service: String, $pathologie: String, $niveauRisque: NiveauRisque) {
      patients(service: $service, pathologie: $pathologie, niveauRisque: $niveauRisque) {
        id nom prenom service pathologie niveauRisque
      }
    }`, vars);
  $('#patients').innerHTML = d.patients.map((p) => `
    <div class="item ${p.id === patientSel ? 'sel' : ''}" data-id="${p.id}">
      <div><b>${esc(p.prenom)} ${esc(p.nom)}</b><br><span class="muted">${esc(p.service)} &middot; ${esc(p.pathologie)}</span></div>
      <span class="risk ${p.niveauRisque}">${p.niveauRisque}</span>
    </div>`).join('') || '<p class="muted">Aucun patient ne correspond.</p>';
  document.querySelectorAll('#patients .item').forEach((el) => el.addEventListener('click', () => afficherFiche(el.dataset.id)));
}

async function afficherFiche(id) {
  patientSel = id;
  document.querySelectorAll('#patients .item').forEach((el) => el.classList.toggle('sel', el.dataset.id === id));
  // UNE seule requete pour tout le dossier consolide
  const { patient: p } = await graphql(`
    query Fiche($id: ID!) {
      patient(id: $id) {
        id nom prenom age service pathologie niveauRisque
        derniereConstante { frequenceCardiaque spo2 temperature horodatage }
        alertes(derniers: 5) { type gravite message horodatage }
        traitements { medicament posologie depuis }
        historiqueSoins(limit: 5) { date acte description }
        interventions { id typeAlerte couvertCNAM tauxRemboursement numeroFeuilleSoins rendezVousId ambulance horodatage }
      }
    }`, { id });
  const c = p.derniereConstante;
  $('#fiche').innerHTML = `
    <div class="section-head" style="margin-top:0">
      <h2>${esc(p.prenom)} ${esc(p.nom)} <span class="muted">(${p.age} ans)</span></h2>
      <span class="risk ${p.niveauRisque}">${p.niveauRisque}</span>
    </div>
    <p class="muted">${esc(p.service)} &middot; ${esc(p.pathologie)}</p>
    ${c ? `<p>Dernieres constantes : <b>${c.frequenceCardiaque}</b> bpm &middot; <b>${c.spo2}</b> % SpO2 &middot; <b>${c.temperature}</b> &deg;C</p>` : ''}
    <h3>Traitement en cours</h3>
    ${table(['Medicament', 'Posologie', 'Depuis'], p.traitements.map((t) => [t.medicament, t.posologie, t.depuis]))}
    <h3 style="margin-top:14px">Alertes recentes</h3>
    ${table(['Type', 'Gravite', 'Message', 'Heure'], p.alertes.map((a) => [a.type, a.gravite, a.message, a.horodatage.replace('T', ' ')]))}
    <h3 style="margin-top:14px">Fiches d'intervention d'urgence</h3>
    ${table(['Fiche', 'Alerte', 'CNAM', 'Feuille de soins', 'RDV', 'Ambulance'], p.interventions.map((i) =>
      [i.id, i.typeAlerte, i.couvertCNAM ? i.tauxRemboursement + ' %' : 'non couvert', i.numeroFeuilleSoins, '#' + i.rendezVousId, i.ambulance ? 'oui' : 'non']))}
    <h3 style="margin-top:14px">Historique de soins</h3>
    ${table(['Date', 'Acte', 'Description'], p.historiqueSoins.map((s) => [s.date, s.acte, s.description]))}`;
}

function table(cols, rows) {
  if (!rows.length) return '<p class="muted">Aucun element.</p>';
  return `<table><tr>${cols.map((c) => `<th>${c}</th>`).join('')}</tr>${rows.map((r) =>
    `<tr>${r.map((v) => `<td>${esc(v)}</td>`).join('')}</tr>`).join('')}</table>`;
}

$('#filtres').addEventListener('submit', (ev) => { ev.preventDefault(); chargerPatients(); });

// ================================================================== RENDEZ-VOUS (REST)
let portailCharge = false;

async function chargerPortail() {
  if (!portailCharge) {
    const patients = await json('/api/patients');
    $('#rdv-patient').innerHTML = patients.map((p) => `<option value="${p.id}">${p.id} - ${esc(p.prenom)} ${esc(p.nom)}</option>`).join('');
    const demain = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
    $('#form-rdv').date.value = demain;
    portailCharge = true;
  }
  const id = $('#rdv-patient').value;
  const [p, rdvs, ordos] = await Promise.all([
    json('/api/patients/' + id), json('/api/patients/' + id + '/rendezvous'), json('/api/patients/' + id + '/prescriptions')]);
  const fp = $('#form-profil');
  fp.telephone.value = p.telephone; fp.email.value = p.email; fp.adresse.value = p.adresse;
  $('#prescriptions').innerHTML = table(['Date', 'Medicament', 'Posologie', 'Medecin'], ordos.map((o) => [o.date, o.medicament, o.posologie, o.medecin]));
  $('#liste-rdv').innerHTML = rdvs.length ? `<table><tr><th>#</th><th>Date</th><th>Medecin</th><th>Motif</th><th>Statut</th><th></th></tr>${rdvs.map((r) => `
    <tr><td>${r.id}</td><td>${esc(r.dateHeure.replace('T', ' ').slice(0, 16))}</td><td>${esc(r.medecin)} <span class="muted">${esc(r.specialite)}</span></td>
    <td>${esc(r.motif)}${r.ambulanceEnvoyee ? ' &middot; <b>ambulance</b>' : ''}</td><td><span class="tag ${r.statut}">${r.statut}</span></td>
    <td>${r.statut !== 'ANNULE' ? `<button class="small" data-annuler="${r.id}">Annuler</button>` : ''}</td></tr>`).join('')}</table>`
    : '<p class="muted">Aucun rendez-vous.</p>';
  document.querySelectorAll('[data-annuler]').forEach((b) => b.addEventListener('click', async () => {
    await json('/api/rendezvous/' + b.dataset.annuler, { method: 'DELETE' });
    chargerPortail();
  }));
  chargerCreneaux();
}

async function chargerCreneaux() {
  const date = $('#form-rdv').date.value;
  const libres = await json('/api/creneaux?date=' + date);
  $('#form-rdv').creneau.innerHTML = libres.map((c) => `<option value="${c}">${c.slice(11, 16)}</option>`).join('') ||
    '<option value="">Aucun creneau libre</option>';
}

$('#rdv-patient').addEventListener('change', chargerPortail);
$('#form-rdv').date.addEventListener('change', chargerCreneaux);

$('#form-rdv').addEventListener('submit', async (ev) => {
  ev.preventDefault();
  const f = ev.target;
  await json('/api/rendezvous', { method: 'POST', body: JSON.stringify({
    patientId: $('#rdv-patient').value, dateHeure: f.creneau.value,
    medecin: f.medecin.value, specialite: f.specialite.value, motif: f.motif.value }) });
  chargerPortail();
});

$('#form-profil').addEventListener('submit', async (ev) => {
  ev.preventDefault();
  const id = $('#rdv-patient').value;
  const p = await json('/api/patients/' + id);
  const f = ev.target;
  await json('/api/patients/' + id, { method: 'PUT', body: JSON.stringify({ ...p, telephone: f.telephone.value, email: f.email.value, adresse: f.adresse.value }) });
  ev.submitter.textContent = 'Enregistre !';
  setTimeout(() => { ev.submitter.textContent = 'Mettre a jour'; }, 1500);
});

// ================================================================== CNAM (SOAP)
// Le navigateur envoie une vraie enveloppe SOAP (XML) a la gateway, qui la transmet au service.
function enveloppe(op, f) {
  const params = {
    verifierDroitsCNAM: `<patientId>${f.patientId}</patientId><codeActe>${f.codeActe}</codeActe>`,
    emettreFeuilleDeSoins: `<patientId>${f.patientId}</patientId><codeActe>${f.codeActe}</codeActe><coefficient>${f.coefficient}</coefficient>`,
    consulterHistorique: `<patientId>${f.patientId}</patientId>`,
  }[op];
  return `<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:d="http://smarthealth.com/dossier">
  <soapenv:Body>
    <d:${op}>${params}</d:${op}>
  </soapenv:Body>
</soapenv:Envelope>`;
}

const val = (node, tag) => node.getElementsByTagName(tag)[0]?.textContent ?? '';

document.querySelectorAll('#form-cnam [data-op]').forEach((b) => b.addEventListener('click', async () => {
  const op = b.dataset.op;
  const f = Object.fromEntries(new FormData($('#form-cnam')));
  const req = enveloppe(op, f);
  $('#soap-req').textContent = req;
  const r = await fetch('/ws/dossier', { method: 'POST', headers: { 'Content-Type': 'text/xml; charset=utf-8' }, body: req });
  const xml = await r.text();
  $('#soap-rep').textContent = xml.replace(/></g, '>\n<');
  const doc = new DOMParser().parseFromString(xml, 'text/xml');
  const out = $('#cnam-resultat');
  if (op === 'verifierDroitsCNAM') {
    const ok = val(doc, 'couvert') === 'true';
    out.innerHTML = `<div class="result ${ok ? 'ok' : 'ko'}"><b>${esc(val(doc, 'nomComplet') || f.patientId)}</b> &middot; ${esc(val(doc, 'matriculeCNAM'))}<br>
      Filiere : ${esc(val(doc, 'filiere'))} &middot; Taux : <b>${esc(val(doc, 'tauxRemboursement'))} %</b><br>${esc(val(doc, 'message'))}</div>`;
  } else if (op === 'emettreFeuilleDeSoins') {
    out.innerHTML = `<div class="result ok"><b>${esc(val(doc, 'numero'))}</b> &middot; ${esc(val(doc, 'libelleActe'))} (x${esc(val(doc, 'coefficient'))})<br>
      Total ${esc(val(doc, 'montantTotal'))} TND &middot; CNAM ${esc(val(doc, 'partCNAM'))} TND &middot; Patient ${esc(val(doc, 'partPatient'))} TND<br>
      <span class="muted">Signature ${esc(val(doc, 'signature'))}</span></div>`;
  } else {
    const feuilles = [...doc.getElementsByTagName('feuille')];
    out.innerHTML = '<div class="result">' + table(['Numero', 'Acte', 'Total', 'CNAM', 'Patient'],
      feuilles.map((x) => [val(x, 'numero'), val(x, 'codeActe'), val(x, 'montantTotal'), val(x, 'partCNAM'), val(x, 'partPatient')])) + '</div>';
  }
}));
