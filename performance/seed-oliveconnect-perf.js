// Jeu géographique déterministe : 3 000 vergers, 30 000 relevés, météo et alertes fictives.
// À exécuter uniquement après avoir sélectionné la base oliveconnect_perf.
if (db.getName() !== "oliveconnect_perf") throw new Error("Sécurité: base attendue oliveconnect_perf, base actuelle=" + db.getName());
const farmer = db.utilisateurs.findOne({ role: "AGRICULTEUR", actif: true });
if (!farmer) throw new Error("Démarrer d'abord l'application sur oliveconnect_perf pour initialiser un compte agriculteur de démonstration.");
db.pressoirs.updateOne({ code: "PRS-DEMO-01" }, { $setOnInsert: {
  code: "PRS-DEMO-01", nom: "Pressoir de démonstration", adresse: "Sfax",
  localisation: { type: "Point", coordinates: [10.76, 34.74] }, capaciteJournaliere: 10000
} }, { upsert: true });
const varietyId = ObjectId("64c000000000000000000001");
db.varietes.updateOne({ _id: varietyId }, { $set: { code: "PERF-CHE", nom: "Chetoui performance", typeOlive: "HUILE", rendementMoyen: 1200, periodeRecolte: "09-12" } }, { upsert: true });
const varietyRef = { _id: varietyId, code: "PERF-CHE", nom: "Chetoui performance", typeOlive: "HUILE" };
const gardenWrites = [];
for (let i = 1; i <= 3000; i++) {
  const id = ObjectId(i.toString(16).padStart(24, "0"));
  const area = 2 + (i % 20) * 0.25;
  const trees = 80 + (i % 40) * 5;
  const niveau = i % 101;
  const statut = ["NON_MUR", "MATURE", "EN_RECOLTE", "RECOLTE"][i % 4];
  const lon = 10.71 + ((i * 17) % 900) / 10000;
  const lat = 34.695 + ((i * 29) % 900) / 10000;
  const code = "PERF-VRG-" + String(i).padStart(4, "0");
  const doc = { _id: id, code, nom: "Verger performance " + i, actif: true, agriculteurId: farmer._id,
    localisation: { type: "Point", coordinates: [lon, lat] },
    parcelles: [{ code: "PERF-PAR-" + String(i).padStart(4, "0"), superficie: area, nbArbres: trees, variete: varietyRef }],
    superficie: area, nbArbres: trees,
    statut: { valeur: statut, source: "RELEVE", campagne: "2026-2027", date: new Date("2026-09-01T00:00:00Z") },
    rendementEstime: 900 + (i % 600), maturite: { niveau, dateReleve: new Date("2026-12-01T00:00:00Z"), source: "CAPTEUR" } };
  const insertId = doc._id;
  delete doc._id; // _id est immuable : le renseigner uniquement lors de la première insertion.
  gardenWrites.push({ updateOne: { filter: { code }, update: { $set: doc, $setOnInsert: { _id: insertId } }, upsert: true } });
  if (gardenWrites.length === 500 || i === 3000) { db.vergers.bulkWrite(gardenWrites, { ordered: false }); gardenWrites.length = 0; }
}
const maturityWrites = [];
for (let i = 1; i <= 3000; i++) {
  const vergerId = ObjectId(i.toString(16).padStart(24, "0"));
  for (let j = 0; j < 10; j++) {
    const dateReleve = new Date(Date.UTC(2026, 8, 1 + j));
    const niveau = (i * 7 + j * 9) % 101;
    maturityWrites.push({ updateOne: { filter: { vergerId, dateReleve }, update: { $set: { vergerId, dateReleve, niveau, source: "CAPTEUR" } }, upsert: true } });
    if (maturityWrites.length === 500) { db.releves_maturite.bulkWrite(maturityWrites, { ordered: false }); maturityWrites.length = 0; }
  }
}
if (maturityWrites.length) db.releves_maturite.bulkWrite(maturityWrites, { ordered: false });
const weatherWrites = [];
for (let i = 1; i <= 1000; i++) {
  const position = { type: "Point", coordinates: [10.715 + ((i * 17) % 900) / 10000, 34.695 + ((i * 29) % 900) / 10000] };
  const doc = { _id: ObjectId("e" + i.toString(16).padStart(23, "0")), dateMesure: new Date(Date.now() - i * 60000),
    position, temperature: 12 + (i % 25), pluviometrie: i % 8, vitesseVent: i % 35, prevision: false, source: "CAPTEUR" };
  weatherWrites.push({ replaceOne: { filter: { _id: doc._id }, replacement: doc, upsert: true } });
  if (weatherWrites.length === 500) { db.mesures_meteo.bulkWrite(weatherWrites, { ordered: false }); weatherWrites.length = 0; }
}
if (weatherWrites.length) db.mesures_meteo.bulkWrite(weatherWrites, { ordered: false });
const alertWrites = [];
for (let i = 1; i <= 300; i++) {
  const orchardId = ObjectId(i.toString(16).padStart(24, "0"));
  const orchard = db.vergers.findOne({ _id: orchardId }, { code: 1, nom: 1, agriculteurId: 1, localisation: 1 });
  const doc = { _id: ObjectId("f" + i.toString(16).padStart(23, "0")), type: ["MATURITE", "PLUIE", "RAVAGEURS", "AUTRE"][i % 4],
    description: "Alerte fictive pour test de performance", position: orchard.localisation, urgente: i % 3 === 0,
    statut: ["NOUVELLE", "EN_TRAITEMENT", "TRAITEE", "CLOTUREE"][i % 4], dateSignalement: new Date(Date.now() - i * 60000),
    agriculteurId: orchard.agriculteurId, verger: { _id: orchard._id, code: orchard.code, nom: orchard.nom } };
  alertWrites.push({ replaceOne: { filter: { _id: doc._id }, replacement: doc, upsert: true } });
  if (alertWrites.length === 250) { db.alertes.bulkWrite(alertWrites, { ordered: false }); alertWrites.length = 0; }
}
if (alertWrites.length) db.alertes.bulkWrite(alertWrites, { ordered: false });
const perfGardenIds = db.vergers.distinct("_id", { code: /^PERF-VRG-/ });
printjson({ database: db.getName(), vergers: perfGardenIds.length,
  releves: db.releves_maturite.countDocuments({ vergerId: { $in: perfGardenIds } }),
  meteo: db.mesures_meteo.countDocuments({ source: "CAPTEUR" }),
  alertes: db.alertes.countDocuments({ description: "Alerte fictive pour test de performance" }) });
