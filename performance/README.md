# Performance OliveConnect — environnement isolé

Ces scripts ne touchent jamais à `oliveconnect`. Ils refusent de tourner si la base active n'est pas `oliveconnect_perf`.

## Préparer le schéma et le jeu

Dans PowerShell, à la racine du dépôt. Comme `mongosh` est dans ton dossier Téléchargements et pas dans `PATH`, définis son chemin une fois :

```powershell
$mongosh = 'C:\Users\eyach\Downloads\mongosh-2.12.0-win32-x64\mongosh-2.12.0-win32-x64\bin\mongosh.exe'
$uri = 'mongodb://localhost:27017/oliveconnect_test'
& $mongosh $uri --file backend/src/main/resources/mongodb/olive_schema.js
```

La commande ci-dessus valide d'abord le script sur une base de test. Garde `MONGODB_AUTO_INDEX_CREATION=true` tant que cette étape n'a pas été vérifiée. Initialise ensuite la base de performance séparée :

```powershell
$env:MONGODB_URI = 'mongodb://localhost:27017/oliveconnect_perf'
$env:MONGODB_AUTO_INDEX_CREATION = 'true'
$env:SERVER_PORT = '8082'
cd backend
.\mvnw.cmd spring-boot:run
```

Laisse l'application initialiser le compte de démonstration, puis arrête-la. Dans un second terminal, exécute le schéma et les données dans `oliveconnect_perf` :

```powershell
cd 'C:\Users\eyach\Downloads\projet olive\project_OliveConnect_demi_final'
& $mongosh 'mongodb://localhost:27017/oliveconnect_perf' --file backend/src/main/resources/mongodb/olive_schema.js
& $mongosh 'mongodb://localhost:27017/oliveconnect_perf' --file performance/seed-oliveconnect-perf.js
```

Le script met à jour par code métier et par `(vergerId, dateReleve)`, sans supprimer de documents. Il produit 3 000 vergers, 30 000 lectures, 1 000 mesures météo et 300 alertes fictives géolocalisées. Redémarre ensuite l'API avec `MONGODB_URI` pointant sur `oliveconnect_perf`.

## Mesurer

```powershell
& $mongosh 'mongodb://localhost:27017/oliveconnect_perf' --file performance/explain-oliveconnect-perf.js
$env:OLIVE_PERF_BASE_URL = 'http://localhost:8082'
$env:OLIVE_PERF_USERS = '100'
$env:OLIVE_PERF_ITERATIONS = '1' # premier contrôle : 100 requêtes/scénario
$env:OLIVE_PERF_EMAIL = 'agriculteur@oliveconnect.tn'
$env:OLIVE_PERF_PASSWORD = 'Olive123!'
python performance/load-test.py
```

Le test envoie 500 requêtes par scénario avec 100 threads par défaut. Il mesure la carte publique filtrée, la carte connectée et la recherche géographique. Les identifiants de démonstration ne doivent être utilisés que dans `oliveconnect_perf`. Pour un autre environnement, définis `OLIVE_PERF_TOKEN` ou les deux variables de connexion.

Pour l’écran administrateur de supervision, configure `OLIVECONNECT_BACKUP_DIR` vers un dossier serveur réservé aux archives et `MONGODUMP_EXECUTABLE` avec le chemin complet de `mongodump.exe` si l’outil n’est pas dans `PATH`. Le bouton crée une archive compressée de la base courante; il ne restaure ni ne supprime d’archive.

## Rapport à compléter après exécution

| Mesure | Avant index/schema | Après index/schema | Cible |
|---|---:|---:|---:|
| Carte publique filtrée (p95) | à mesurer | à mesurer | < 10 s |
| Carte connectée (p95) | à mesurer | à mesurer | < 10 s |
| Météo et alertes proches (p95) | à mesurer | à mesurer | < 10 s |
| `docsExamined` / `nReturned` | à relever dans `explain()` | à relever dans `explain()` | examiner les scans complets |

Les dernières mesures, avec 100 utilisateurs simultanés et 500 appels par scénario (`OLIVE_PERF_ITERATIONS=5`), sont consignées dans `rapport-modele-mongodb.md`. Le test compare le p95 à l'objectif de 10 secondes.
