// =====================================================================
// OliveConnect : schéma MongoDB (21 collections, validateurs, index)
// Usage test : mongosh "mongodb://localhost:27017/oliveconnect_test" --file olive_schema.js
// Le script est rejouable : il crée les collections absentes et met à jour
// le validateur des collections existantes (collMod). Les index existants
// identiques sont ignorés par MongoDB.
// =====================================================================

// ---------- briques réutilisables --------------------------------------
const S   = { bsonType: "string" };
const NN  = { bsonType: "number", minimum: 0 };                          // >= 0
const POS = { bsonType: "number", minimum: 0, exclusiveMinimum: true };  // > 0
const PCT = { bsonType: "number", minimum: 0, maximum: 100 };            // pourcentage
const B   = { bsonType: "bool" };
const D   = { bsonType: "date" };
const ID  = { bsonType: "objectId" };
const E   = (...v) => ({ bsonType: "string", enum: v });
const obj = (required, properties) => ({ bsonType: "object", required, properties });
const arr = (items, maxItems) => ({ bsonType: "array", items, maxItems });

// ---------- énumérations du diagramme de classes (v3) ------------------
const ROLES          = ["AGRICULTEUR", "RESPONSABLE_COLLECTE", "CHEF_EQUIPE",
                        "RESPONSABLE_LOGISTIQUE", "RESPONSABLE_PRESSOIR", "ADMINISTRATEUR"];
const STATUT_INSCR   = ["EN_ATTENTE", "VALIDEE", "REFUSEE"];
const TYPE_OLIVE     = ["TABLE", "HUILE", "MIXTE"];
const STATUT_VERGER  = ["NON_MUR", "MATURE", "EN_RECOLTE", "RECOLTE"];
const SOURCE_DONNEE  = ["SAISIE_MANUELLE", "CAPTEUR", "SYSTEME_PRESSOIR"];
const TYPE_RECOLTE   = ["PLANIFIEE", "URGENTE"];
const STATUT_DEMANDE = ["SOUMISE", "VALIDEE", "REFUSEE", "ANNULEE"];
const TYPE_ALERTE    = ["MATURITE", "PLUIE", "RAVAGEURS", "AUTRE"];
const STATUT_ALERTE  = ["NOUVELLE", "EN_TRAITEMENT", "TRAITEE", "CLOTUREE"];
const STATUT_COLLECTE = ["A_PLANIFIER", "PLANIFIEE", "EN_COURS", "TERMINEE", "ANNULEE"];
const STATUT_TOURNEE = ["PLANIFIEE", "DEMARREE", "TERMINEE", "ANNULEE"];
const ETAT_RESSOURCE = ["DISPONIBLE", "MAINTENANCE", "HORS_SERVICE"];
const TYPE_RESSOURCE = ["OUVRIER", "TRACTEUR", "BENNE", "MATERIEL"];   // sous-classes de Ressource
const TYPE_MATERIEL  = ["FILET", "VIBRATEUR"];
const QUALITE        = ["EXTRA", "BONNE", "MOYENNE", "DEFECTUEUSE"];
const TYPE_INDIC     = ["RENDEMENT_VERGER", "DELAI_COLLECTE", "TAUX_REMPLISSAGE"];
const TYPE_NOTIF     = ["INSCRIPTION", "DEMANDE", "PLANIFICATION", "AVANCEMENT", "ALERTE", "RECEPTION"];
const ENTITE_CIBLE   = ["VERGERS", "PARCELLES", "VARIETES", "RESSOURCES", "PRESSOIRS",
                        "METEO", "MATURITE", "CAPACITE"];
const STATUT_IMPORT  = ["SUCCES", "PARTIEL", "ECHEC"];

// ---------- value object Coordonnee -> GeoJSON Point -------------------
// Piège : GeoJSON = [longitude, latitude] (la longitude vient en premier).
const POINT = obj(["type", "coordinates"], {
  type: E("Point"),
  coordinates: { bsonType: "array", minItems: 2, maxItems: 2,
    items: [ { bsonType: "number", minimum: -180, maximum: 180 },
             { bsonType: "number", minimum:  -90, maximum:  90 } ] }
});

// ---------- copies partielles (références étendues) --------------------
const REF_VERGER    = obj(["_id", "code", "nom"], { _id: ID, code: S, nom: S });
const REF_PRESSOIR  = obj(["_id", "code", "nom"], { _id: ID, code: S, nom: S });
const REF_USER      = obj(["_id", "nom", "prenom"], { _id: ID, nom: S, prenom: S });
const REF_BENNE     = obj(["_id", "code", "capaciteMax"], { _id: ID, code: S, capaciteMax: POS });
const REF_VARIETE   = obj(["_id", "code", "nom", "typeOlive"],
                          { _id: ID, code: S, nom: S, typeOlive: E(...TYPE_OLIVE) });
const REF_RESSOURCE = obj(["_id", "code", "libelle", "type"],
                          { _id: ID, code: S, libelle: S, type: E(...TYPE_RESSOURCE) });

// ---------- compositions bornées -> tableaux imbriqués -----------------
const PARCELLE = obj(["code", "superficie", "nbArbres", "variete"],
  { code: S, superficie: POS, nbArbres: NN, variete: REF_VARIETE });
const SAISIE = obj(["_id", "dateSaisie", "quantite", "statutVerger", "saisiParId"],
  { _id: ID, dateSaisie: D, quantite: NN, statutVerger: E(...STATUT_VERGER),
    commentaire: S, corrigee: B, saisiParId: ID });
const AFFECTATION = obj(["_id", "ressource", "dateDebut", "dateFin", "quantite", "affecteParId"],
  { _id: ID, ressource: REF_RESSOURCE, dateDebut: D, dateFin: D,
    quantite: { bsonType: "number", minimum: 1 }, affecteParId: ID });

// $jsonSchema ne sait pas comparer deux champs : on ajoute des clauses $expr.
const valid = (schema, ...exprs) =>
  exprs.length ? { $and: [ { $jsonSchema: schema }, ...exprs.map(e => ({ $expr: e })) ] }
               : { $jsonSchema: schema };

// =====================================================================
// 1. VALIDATEURS
// =====================================================================
const SCHEMAS = {

  // --- comptes et accès ------------------------------------------------
  roles: valid(obj(["_id", "droits"], {
    _id: S,                       // = Role.nom (unique par construction)
    libelle: S,
    droits: arr(S, 100)           // N-N Role-Droit : codes de droits, d'un seul côté
  })),

  droits: valid(obj(["_id"], { _id: S, description: S })),   // _id = Droit.code

  utilisateurs: valid({
    bsonType: "object",
    required: ["nom", "prenom", "email", "motDePasse", "actif", "dateCreation", "role"],
    properties: {
      nom: S, prenom: S,
      email: { bsonType: "string", pattern: "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$" },
      motDePasse: S,              // hash bcrypt, jamais en clair
      telephone: S, actif: B, dateCreation: D,
      role: E(...ROLES),          // = Role._id
      adhesion: obj(["numeroAdherent", "dateAdhesion"],            // sous-classe Agriculteur
                    { numeroAdherent: S, adresse: S, dateAdhesion: D }),
      pressoirId: ID              // Pressoir « emploie » le Responsable du pressoir
    },
    // I6 : rôle AGRICULTEUR  <=>  adhesion présent
    oneOf: [
      { properties: { role: E("AGRICULTEUR") }, required: ["adhesion"] },
      { properties: { role: E(...ROLES.filter(r => r !== "AGRICULTEUR")) },
        not: { required: ["adhesion"] } }
    ]
  }),

  demandes_inscription: valid(obj(
    ["nom", "prenom", "email", "telephone", "adresseVerger", "dateDemande", "statut"], {
    nom: S, prenom: S, email: S, telephone: S, adresseVerger: S, dateDemande: D,
    statut: E(...STATUT_INSCR), motifRefus: S,
    traiteParId: ID,              // «ADM» traite
    utilisateurId: ID             // compte créé (0..1 - 0..1)
  })),

  // --- vergers et données terrain -------------------------------------
  varietes: valid(obj(["code", "nom", "typeOlive"], {
    code: S, nom: S, typeOlive: E(...TYPE_OLIVE), rendementMoyen: NN, periodeRecolte: S
  })),

  vergers: valid(obj(
    ["code", "nom", "actif", "agriculteurId", "localisation", "parcelles",
     "superficie", "nbArbres", "statut"], {
    code: S, nom: S, actif: B,
    agriculteurId: ID,                              // agrégation : référence
    localisation: POINT,
    parcelles: arr(PARCELLE, 50),                   // composition bornée : imbriquée
    superficie: NN, nbArbres: NN,                   // dérivés (somme des parcelles)
    maturite: obj(["niveau", "dateReleve", "source"],        // subset du dernier relevé
                  { niveau: PCT, dateReleve: D, source: E(...SOURCE_DONNEE) }),
    statut: obj(["valeur", "source", "campagne", "date"], {  // deux sources + campagne
      valeur: E(...STATUT_VERGER), source: E("RELEVE", "SAISIE", "INITIAL"),
      campagne: { bsonType: "string", pattern: "^[0-9]{4}-[0-9]{4}$" }, date: D }),
    rendementEstime: NN
  })),

  releves_maturite: valid(obj(["vergerId", "dateReleve", "niveau", "source"], {
    vergerId: ID, dateReleve: D, niveau: PCT, source: E(...SOURCE_DONNEE)
  })),

  mesures_meteo: valid(obj(["dateMesure", "position", "temperature", "pluviometrie", "prevision"], {
    dateMesure: D, position: POINT, temperature: { bsonType: "number" },
    pluviometrie: NN, vitesseVent: NN, prevision: B,
    source: E("SAISIE_MANUELLE", "CAPTEUR")
  })),

  alertes: valid(obj(
    ["type", "position", "urgente", "statut", "dateSignalement", "agriculteurId", "verger"], {
    type: E(...TYPE_ALERTE), description: S, position: POINT, photoUrl: S, urgente: B, clientRequestId: S,
    statut: E(...STATUT_ALERTE),
    dateSignalement: D, datePriseEnCharge: D, dateTraitement: D, dateCloture: D, clientRequestId: S,
    agriculteurId: ID, verger: REF_VERGER,
    traiteParId: ID               // «RC» traite
  })),

  // --- collectes et tournées ------------------------------------------
  demandes_recolte: valid(obj(
    ["numeroSuivi", "type", "dateSouhaitee", "statut", "dateDeclaration", "agriculteurId", "verger"], {
    numeroSuivi: S, type: E(...TYPE_RECOLTE), dateSouhaitee: D, quantiteEstimee: NN,
    photoUrl: S, remarque: S, statut: E(...STATUT_DEMANDE), motifRefus: S, dateDeclaration: D,
    agriculteurId: ID, verger: REF_VERGER,
    traiteParId: ID               // «RC» valide ou refuse
  })),

  collectes: valid({
    bsonType: "object",
    required: ["datePrevue", "urgente", "statut", "agriculteurId", "verger"],
    properties: {
      datePrevue: D, dateReelle: D, ordrePassage: { bsonType: "number", minimum: 1 },
      urgente: B, quantiteEstimee: NN, quantiteRecoltee: NN, statut: E(...STATUT_COLLECTE),
      agriculteurId: ID, verger: REF_VERGER,
      demandeId: ID, alerteId: ID,                  // origine (I5)
      tourneeId: ID,                                // agrégation Tournee-Collecte
      saisies: arr(SAISIE, 100)                     // composition bornée : imbriquée
    },
    // I5 : une collecte a une demande OU une alerte d'origine (au moins une)
    anyOf: [ { required: ["demandeId"] }, { required: ["alerteId"] } ]
  }),

  tournees: valid(obj(
    ["code", "heureDebut", "heureFin", "statut", "chefEquipe", "planifieParId",
     "pressoir", "affectations"], {
    code: S, heureDebut: D, heureFin: D, statut: E(...STATUT_TOURNEE), quantiteTotale: NN,
    chefEquipe: REF_USER,         // «CE» pilote (copie nom, prénom)
    planifieParId: ID,            // «RC» planifie
    pressoir: REF_PRESSOIR,
    affectations: arr(AFFECTATION, 100)             // classe d'association : imbriquée
  }),
    { $lt: ["$heureDebut", "$heureFin"] },
    { $allElementsTrue: [ { $map: { input: { $ifNull: ["$affectations", []] }, as: "a",
        in: { $lt: ["$$a.dateDebut", "$$a.dateFin"] } } } ] }
  ),

  // --- ressources (héritage polymorphe) -------------------------------
  ressources: valid({
    bsonType: "object",
    required: ["type", "code", "libelle", "etat"],
    properties: {
      type: E(...TYPE_RESSOURCE), code: S, libelle: S, etat: E(...ETAT_RESSOURCE),
      version: NN,   // incrémenté à chaque affectation : sert de verrou pour RG2 (voir le document)
      // OuvrierSaisonnier
      nom: S, prenom: S, telephone: S, specialite: S,
      // Tracteur
      immatriculation: S, capaciteTraction: NN,
      // Benne
      capaciteMax: POS, chargeActuelle: NN,
      // Materiel (Materiel.type renommé typeMateriel pour ne pas heurter « type »)
      typeMateriel: E(...TYPE_MATERIEL), quantiteStock: NN, seuilApprovisionnement: NN
    },
    oneOf: [
      { properties: { type: E("OUVRIER") },  required: ["nom", "prenom"] },
      { properties: { type: E("TRACTEUR") }, required: ["immatriculation"] },
      { properties: { type: E("BENNE") },    required: ["capaciteMax", "chargeActuelle"] },
      { properties: { type: E("MATERIEL") }, required: ["typeMateriel", "quantiteStock"] }
    ]
  },
    // Benne.chargeActuelle <= capaciteMax
    { $or: [ { $ne: ["$type", "BENNE"] }, { $lte: ["$chargeActuelle", "$capaciteMax"] } ] }
  ),

  // --- pressoir -------------------------------------------------------
  pressoirs: valid(obj(["code", "nom", "localisation", "capaciteJournaliere"], {
    code: S, nom: S, adresse: S, localisation: POINT, capaciteJournaliere: POS
  })),

  capacites_pressoir: valid(obj(
    ["pressoirId", "dateApplication", "dateMaj", "capaciteDisponible", "source"], {
    pressoirId: ID, dateApplication: D, dateMaj: D, capaciteDisponible: NN,
    source: E(...SOURCE_DONNEE)
  })),

  receptions_pressoir: valid(obj(
    ["dateReception", "poidsNet", "quantiteChargee", "qualite", "confirmee",
     "tourneeId", "benne", "pressoir", "enregistreParId"], {
    dateReception: D, poidsNet: NN, quantiteChargee: NN, qualite: E(...QUALITE),
    acidite: NN, tauxRemplissage: { bsonType: "number", minimum: 0, maximum: 1 },
    ecartDeclare: { bsonType: "number" }, confirmee: B,
    tourneeId: ID, benne: REF_BENNE, pressoir: REF_PRESSOIR,
    enregistreParId: ID           // «RP» enregistre
  })),

  // --- transverse -----------------------------------------------------
  notifications: valid(obj(["destinataireId", "type", "message", "dateEnvoi", "lue"], {
    destinataireId: ID, type: E(...TYPE_NOTIF), message: S, dateEnvoi: D, lue: B,
    entiteType: S, entiteId: ID
  })),

  indicateurs: valid({
    bsonType: "object",
    required: ["type", "somme", "nb", "periodeDebut", "periodeFin", "dateCalcul"],
    properties: {
      type: E(...TYPE_INDIC), somme: { bsonType: "number" }, nb: NN,   // valeur = somme / nb (non stockée)
      periodeDebut: D, periodeFin: D, dateCalcul: D, vergerId: ID, tourneeId: ID
    },
    // I4 : exactement un lien parmi Verger et Tournee {xor}
    oneOf: [ { required: ["vergerId"],  not: { required: ["tourneeId"] } },
             { required: ["tourneeId"], not: { required: ["vergerId"] } } ]
  }),

  // --- import des données externes ------------------------------------
  parametres_import: valid(obj(["entiteCible", "periodicite", "actif", "configureParId"], {
    entiteCible: E(...ENTITE_CIBLE),   // TypeSource est dérivé : pas stocké
    periodicite: S, fichier: S,         // expression cron et fichier côté serveur
    actif: B, derniereExecution: D, configureParId: ID
  })),

  imports: valid(obj(
    ["parametreId", "dateExecution", "fichier", "nbLignesLues", "nbRejets", "statut"], {
    parametreId: ID, dateExecution: D, fichier: S, nbLignesLues: NN, nbRejets: NN,
    statut: E(...STATUT_IMPORT)
  })),

  rejets_import: valid(obj(["importId", "ligne", "motif"], {
    importId: ID, ligne: NN, motif: S, contenuBrut: S
  }))
};

// =====================================================================
// 2. INDEX : [clés, options, requête servie]
// =====================================================================
const partielString = champ => ({ partialFilterExpression: { [champ]: { $type: "string" } } });
const partielId     = champ => ({ partialFilterExpression: { [champ]: { $type: "objectId" } } });

const INDEXES = {
  roles: [], droits: [],
  parametres_import: [
    [ { entiteCible: 1 }, { unique: true }, "une configuration par cible d'import" ]
  ],

  utilisateurs: [
    [ { email: 1 }, { unique: true }, "Q16 connexion" ],
    [ { "adhesion.numeroAdherent": 1 },
      { unique: true, ...partielString("adhesion.numeroAdherent") }, "unicité du n° d'adhérent" ]
  ],
  demandes_inscription: [
    [ { statut: 1, dateDemande: 1 }, {}, "inscriptions à valider (admin)" ]
  ],
  varietes: [
    [ { code: 1 }, { unique: true }, "Q13 clé d'import" ]
  ],
  vergers: [
    [ { code: 1 }, { unique: true, name: "code_1" }, "Q13 clé d'import" ],
    [ { agriculteurId: 1 }, {}, "Q3 mes vergers (RG4)" ],
    [ { agriculteurId: 1, actif: 1, _id: 1 }, {}, "Q1 pages de carte agriculteur" ],
    [ { actif: 1, _id: 1 }, {}, "Q1 pages de carte responsable collecte" ],
    [ { localisation: "2dsphere" }, {}, "Q1 carte : vergers d'une zone" ],
    [ { "statut.valeur": 1, "parcelles.variete._id": 1 }, {}, "Q2 filtres de la carte" ],
    [ { "parcelles.code": 1 }, { unique: true, name: "parcelles.code_1", ...partielString("parcelles.code") },
      "unicité du code de parcelle entre vergers" ]
  ],
  releves_maturite: [
    [ { vergerId: 1, dateReleve: -1 }, { unique: true }, "Q11 dernier relevé, anti-doublon d'import" ]
  ],
  mesures_meteo: [
    [ { position: "2dsphere", dateMesure: -1 }, {}, "Q12 météo récente autour d'un point" ]
  ],
  alertes: [
    [ { statut: 1, urgente: -1, dateSignalement: -1 }, {}, "Q4 alertes ouvertes" ],
    [ { agriculteurId: 1, dateSignalement: -1 }, {}, "Q4 mes alertes (RG4)" ],
    [ { agriculteurId: 1, clientRequestId: 1 },
      { unique: true, ...partielString("clientRequestId") }, "idempotence du signalement hors ligne" ],
    [ { position: "2dsphere" }, {}, "Q5 alertes autour d'un point" ]
  ],
  demandes_recolte: [
    [ { numeroSuivi: 1 }, { unique: true, name: "numeroSuivi_1" }, "Q7 suivi d'une demande" ],
    [ { statut: 1, type: -1, dateDeclaration: 1 }, {}, "Q6 demandes à valider" ],
    [ { agriculteurId: 1, dateDeclaration: -1 }, {}, "Q3 mes demandes (RG4)" ]
  ],
  collectes: [
    [ { demandeId: 1 }, { unique: true, ...partielId("demandeId") }, "une demande donne lieu à au plus une collecte" ],
    [ { alerteId: 1 }, { unique: true, ...partielId("alerteId") }, "une alerte génère au plus une collecte" ],
    [ { tourneeId: 1, ordrePassage: 1 }, {}, "Q8 collectes d'une tournée" ],
    [ { statut: 1, urgente: -1, datePrevue: 1 }, {}, "Q8 collectes à planifier" ],
    [ { agriculteurId: 1, datePrevue: -1 }, {}, "Q7 mes collectes (RG4)" ],
    [ { "verger._id": 1, datePrevue: -1 }, {}, "Q15 rendement par verger" ]
  ],
  tournees: [
    [ { code: 1 }, { unique: true }, "code métier" ],
    [ { "affectations.ressource._id": 1, "affectations.dateDebut": 1, "affectations.dateFin": 1 }, {},
      "Q9 conflit et calendrier d'une ressource (RG2)" ],
    [ { "chefEquipe._id": 1, heureDebut: -1 }, {}, "Q10 tournées d'un chef d'équipe" ],
    [ { heureDebut: 1 }, {}, "calendrier des tournées" ]
  ],
  ressources: [
    [ { code: 1 }, { unique: true }, "Q13 clé d'import" ],
    [ { type: 1, etat: 1 }, {}, "Q9 ressources disponibles par type" ]
  ],
  notifications: [
    [ { destinataireId: 1, lue: 1, dateEnvoi: -1 }, {}, "Q16 notifications non lues" ],
    [ { dateEnvoi: 1 }, { expireAfterSeconds: 7776000 }, "TTL : suppression après 90 jours" ]
  ],
  pressoirs: [
    [ { code: 1 }, { unique: true }, "Q13 clé d'import" ]
  ],
  capacites_pressoir: [
    [ { pressoirId: 1, dateApplication: 1 }, { unique: true }, "Q13 / RG7 capacité par jour" ]
  ],
  receptions_pressoir: [
    [ { tourneeId: 1 }, {}, "Q14 réceptions d'une tournée" ],
    [ { "pressoir._id": 1, dateReception: -1 }, {}, "Q15 réceptions par pressoir" ],
    [ { dateReception: 1, "benne._id": 1 }, {}, "F5 taux de remplissage sur la période" ]
  ],
  indicateurs: [
    [ { type: 1, periodeDebut: -1 }, {}, "Q15 tableau de bord par type" ],
    [ { vergerId: 1, type: 1, periodeDebut: -1 }, {}, "Q15 indicateurs d'un verger" ]
  ],
  imports: [
    [ { parametreId: 1, dateExecution: -1 }, {}, "supervision des imports" ]
  ],
  rejets_import: [
    [ { importId: 1, ligne: 1 }, {}, "rejets d'un import" ]
  ]
};

// =====================================================================
// 3. APPLICATION
// =====================================================================
const existantes = db.getCollectionNames();
for (const [nom, validator] of Object.entries(SCHEMAS)) {
  const opts = { validator, validationLevel: "strict", validationAction: "error" };
  if (existantes.includes(nom)) db.runCommand({ collMod: nom, ...opts });
  else db.createCollection(nom, opts);
}
let nbIndex = 0;
for (const [nom, liste] of Object.entries(INDEXES)) {
  const collection = db.getCollection(nom);
  const existingIndexes = collection.getIndexes();
  for (const [cles, options] of liste) {
    const equivalent = existingIndexes.find(index =>
      EJSON.stringify(index.key) === EJSON.stringify(cles)
      && Boolean(index.unique) === Boolean((options || {}).unique)
      && EJSON.stringify(index.partialFilterExpression || {})
        === EJSON.stringify((options || {}).partialFilterExpression || {})
    );
    if (equivalent) {
      print(`Index déjà présent, conservé: ${nom}.${equivalent.name}`);
      continue;
    }
    collection.createIndex(cles, options || {});
    nbIndex++;
  }
}
print(`OliveConnect : ${Object.keys(SCHEMAS).length} collections, ${nbIndex} index (hors _id).`);
