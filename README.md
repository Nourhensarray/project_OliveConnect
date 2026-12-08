# Zaytouna

Plateforme de gestion de la chaîne oléicole (vergers, collectes, tournées, logistique, pressoir). Zaytouna est le nom affiché dans l’interface; le dépôt, les adresses de démonstration et la base MongoDB conservent leurs identifiants techniques existants. Le projet est structuré en deux dossiers :

- `backend/` — API REST Spring Boot 4 (Java 17, Spring Security + JWT, MongoDB)
- `frontend/` — Application Web Angular 21

## Partie A — Gestion des comptes et des droits

### Rôles pris en charge
- `ADMINISTRATEUR` — Administrateur
- `AGRICULTEUR` — Agriculteur
- `RESPONSABLE_COLLECTE` — Responsable de collecte
- `CHEF_EQUIPE` — Chef d'équipe
- `RESPONSABLE_LOGISTIQUE` — Responsable logistique
- `RESPONSABLE_PRESSOIR` — Responsable du pressoir

### Fonctionnalités implémentées
- Création des comptes utilisateurs (`POST /api/users`, réservé à `ADMINISTRATEUR`)
- Connexion sécurisée avec email et mot de passe (`POST /api/auth/login`, JWT Bearer + contrôle compte actif)
- Gestion des rôles et matrice des droits en base MongoDB (`GET /api/roles`, `PUT /api/roles/{nom}`, `GET /api/droits`, `POST /api/droits`, `PATCH /api/users/{id}/role`)
- Modification, réinitialisation de mot de passe, activation et désactivation des comptes (`PUT /api/users/{id}`, `PATCH /api/users/{id}/deactivate`, `PATCH /api/users/{id}/activate`)
- Consultation et ajout de vergers en base MongoDB (`GET /api/vergers`, `POST /api/vergers`), filtrés automatiquement selon les droits (`CONSULTER_TOUS_VERGERS` vs `CONSULTER_SES_VERGERS`)
- Protection des routes Angular (`authGuard`, `roleGuard`) et des API Spring Security (`@PreAuthorize`, `SecurityConfig`) selon le rôle et les droits dynamiques (`CONSULTER_TABLEAU_BORD`, `CONSULTER_TOUS_VERGERS`, `CONSULTER_SES_VERGERS`, etc.)

## Partie B & F5 — Sécurité Spring Security & Tableau de bord des performances

- **Spring Security** : authentification via `AuthenticationManager` + JWT (`JwtAuthenticationFilter`), hachage BCrypt (`PasswordConfig`), protection des endpoints et contrôle d'accès par rôle et par droit dynamique.
- **F5 Tableau de bord des performances** (`GET /api/performances`, `POST /api/performances/recalculer`) :
  - **Rendement par verger** (`collectes` agrégées par `verger._id`, rapporté à la superficie et au nombre d'arbres).
  - **Délais de collecte** (écart `dateReelle - datePrevue` et taux de respect des délais).
  - **Taux de remplissage des bennes** (`receptions_pressoir` agrégées par `benne._id`).
  - Possibilité de sauvegarder les indicateurs agrégés dans la collection `indicateurs`.

## Lancement

### 1. Base MongoDB
Démarrer MongoDB sur `localhost:27017` (base `oliveconnect`). Le backend initialise les droits et les 6 rôles. Les comptes et données de démonstration sont désactivés par défaut ; pour les activer uniquement dans une base locale de développement, définir `OLIVECONNECT_DEMO_DATA_ENABLED=true` avant de démarrer le backend :

```powershell
$env:OLIVECONNECT_DEMO_DATA_ENABLED = "true"
```

- **Administrateur** : `admin@oliveconnect.tn` / `Admin123!`
- **Agriculteur** : `agriculteur@oliveconnect.tn` / `Olive123!`

Ne jamais activer cette option en production. Les mots de passe de démonstration sont publics et réservés au développement local.

### 2. Backend (`backend/`)
```bash
cd backend
./mvnw.cmd spring-boot:run
```
API disponible sur `http://localhost:8081`.

### 3. Frontend (`frontend/`)
```bash
cd frontend
npm install
npm start
```
Application disponible sur `http://localhost:4200` (proxy `/api` configuré vers `http://localhost:8081`).

## Déploiement Render avec Nginx

L'architecture de production prévue est : navigateur → Nginx (frontend Angular et proxy `/api`) → backend Spring Boot privé → MongoDB Atlas. Le service backend et le service Nginx doivent être dans la même région Render afin que Nginx puisse utiliser l'adresse interne du backend.

Le backend requiert `MONGODB_URI`, `JWT_SECRET` (au moins 32 octets), `APP_CORS_ALLOWED_ORIGINS` (URL publique exacte du service Nginx) et `OLIVECONNECT_DEMO_DATA_ENABLED=false`. Conserver le backend comme service privé. Pour le service Nginx public, utiliser le Dockerfile `ngnix/Dockerfile` et définir `BACKEND_PRIVATE_URL` avec l'adresse interne HTTP du backend et son port d'écoute Render, généralement `http://<hote-interne>:10000`. Nginx sert également le build Angular ; les appels API du frontend utilisent des chemins relatifs `/api`.

Déployer d'abord le backend privé, puis Nginx. Vérifier ensuite l'accueil, la connexion, les appels API et les refus 401/403 avant de retirer l'ancien frontend ou backend public.
