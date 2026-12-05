# Rapport technique — modèle MongoDB OliveConnect

## Base et environnement

L’application utilise `oliveconnect` par défaut. Les jeux d’essai sont isolés dans `oliveconnect_test`; le volume de performance est réservé à `oliveconnect_perf`. La connexion applicative est configurable avec `MONGODB_URI`. La création automatique d’index reste active tant que l’exécution de `olive_schema.js` sur la base de test n’a pas été confirmée.

## Imbrication et références

- `vergers.parcelles` est imbriqué et limité à 50 éléments, car les parcelles sont consultées et modifiées avec leur verger. `superficie` et `nbArbres` restent des totaux dérivés et sont recalculés après un import de parcelles.
- Les relevés de maturité restent séparés dans `releves_maturite` pour conserver l’historique. `vergers.maturite` peut servir de copie du relevé courant; la carte connectée sélectionne le dernier relevé trié par date.
- Les utilisateurs, pressoirs, ressources, alertes et mesures météo restent référencés par identifiants. Les vergers gardent une petite référence métier de variété dans chaque parcelle pour rendre la carte et les collectes lisibles sans jointure.
- Les coordonnées sont en GeoJSON `Point` avec l’ordre `[longitude, latitude]`.
- Les imports conservent une exécution dans `imports` et ses lignes rejetées dans `rejets_import`; le fichier source est dans un dossier serveur configurable et le navigateur ne transmet qu’un nom de fichier.

## Index alignés sur les requêtes

| Requête | Index prévu dans `olive_schema.js` |
|---|---|
| Carte et filtre statut/variété | `vergers: {"statut.valeur":1,"parcelles.variete._id":1}` |
| Vergers visibles dans une zone | `vergers: {localisation:"2dsphere"}` |
| Dernier relevé par verger et anti-doublon | `releves_maturite: {vergerId:1,dateReleve:-1}`, unique |
| Météo récente autour d’un point | `mesures_meteo: {position:"2dsphere",dateMesure:-1}` |
| Alertes proches | `alertes: {position:"2dsphere"}` |
| Une configuration par cible d’import | `parametres_import: {entiteCible:1}`, unique |

Les imports matière réutilisent les clés métier pour faire des upserts; les lectures de maturité utilisent `(vergerId,dateReleve)` et les capacités `(pressoirId,dateApplication)`. Les contrôles `explain("executionStats")` sont préparés dans `explain-oliveconnect-perf.js`.

## Résultats de validation

| Contrôle | Résultat observé |
|---|---|
| Build Angular après corrections | Réussi; avertissement existant de dépendance CommonJS Leaflet |
| Suite Maven après corrections | 78 tests réussis; 0 échec, 0 erreur |
| Rejeu du schéma sur `oliveconnect_test` | Réussi deux fois; index équivalents conservés, aucun conflit; 0 nouvel index au second passage |
| Comptages relus dans `oliveconnect_perf` | 3 000 vergers, 30 000 relevés, 1 000 mesures météo et 300 alertes |
| Jeu de 3 000 vergers / 30 000 relevés | Exécuté et confirmé dans `oliveconnect_perf`; second lancement idempotent |
| Carte publique `explain()` relu | Index statut/variété; 750 clés et documents examinés pour 750 résultats; 5 ms |
| Dernier relevé `explain()` relu | Index `vergerId_1_dateReleve_-1`; 10 clés et documents examinés pour 10 résultats; moins de 1 ms |
| Météo proche `explain()` relu | 1 000 documents retournés; 1 183 clés et 1 000 documents examinés; 16 ms |
| Alertes proches `explain()` relu | 300 documents retournés; 367 clés et 300 documents examinés; 6 ms |
| Page carte connectée `explain()` relu | Index `agriculteurId_1_actif_1__id_1`; 500 clés et documents examinés pour 500 résultats; 4 ms |
| Charge HTTP à 100 utilisateurs | Mesure antérieure consignée; non relancée pendant ce lot de corrections |

Mesures HTTP antérieures enregistrées après pagination (500 vergers par page), lecture agrégée des relevés, réponse cartographique compacte et compression gzip : carte publique p95 0,182 s, carte connectée p95 2,799 s, météo/alertes proches p95 0,808 s. Chaque scénario avait traité 500 requêtes avec 100 utilisateurs simultanés et 0 erreur. Ces valeurs n’ont pas été recalculées pendant le présent lot.

Une mesure antérieure, avant ces optimisations, avait atteint le délai de 30 s et provoqué des expirations. La comparaison avant/après le schéma n'a pas été enregistrée; aucun chiffre avant index n'est donc affirmé.
