# CAR-HMS — Équipe 9

Système de gestion des événements de randonnée du club Cairn (SEG 3502, automne 2026).

- Livrable 1 : analyse initiale du domaine — contrats initiaux.
- Livrable 2 : domaine — [`docs/livrable2.md`](docs/livrable2.md).
- **Livrable 3 : infrastructure et système complet** — [`docs/livrable3.md`](docs/livrable3.md).

## Exécuter l'application (Docker Compose)

Prérequis : Docker Desktop démarré.

```bash
docker compose up --build
```

| Service | Adresse |
|---|---|
| Application (Angular, via Nginx) | http://localhost:4200 |
| API REST (Spring Boot) | http://localhost:8080/api |
| Courriels envoyés (Mailpit) | http://localhost:8025 |
| Base de données | PostgreSQL 16 (conteneur `db`, non exposé) |

Arrêt : `docker compose down` (ajouter `-v` pour effacer la base et recréer les données de démonstration).

## Comptes de test

Créés automatiquement au premier démarrage si la base est vide.

| Rôle | Courriel | Mot de passe |
|---|---|---|
| Administrateur | `admin@cairn.ca` | `Admin123!` |
| Organisateur de randonnée (certificat valide, niveau expert) | `organisateur@cairn.ca` | `Organisateur123!` |
| Randonneur (intermédiaire) | `randonneur@cairn.ca` | `Randonneur123!` |
| Randonneur (débutant) | `debutant@cairn.ca` | `Debutant123!` |

**Codes d'invitation** pour enregistrer un nouveau randonneur : `CAIRN-2026`, `CAIRN-BIENVENUE`.

## Fermer une randonnée et envoyer un rappel sans attendre l'échéance

Le planificateur Spring exécute les traitements
automatiques toutes les 60 secondes.

- UC-08 : fermeture des inscriptions après la date limite.
- UC-09 : envoi des rappels la veille du départ.
- Les randonnées annulées sont exclues des rappels.
- Si le service météo est indisponible, le rappel est
  envoyé sans prévisions météorologiques.

### Démonstration

1. Démarrer l'application avec Docker Compose.
2. Se connecter comme administrateur.
3. Ouvrir http://localhost:4200/admin.
4. Cliquer sur **Exécuter les traitements automatiques**.
5. Se connecter comme organisateur pour vérifier les
   statuts des randonnées de démonstration.
6. Ouvrir http://localhost:8025 pour consulter les rappels.

Les données de démonstration comprennent :

- DEMO - Rappel automatique
- DEMO - Fermeture automatique
- DEMO - Randonnée annulée

L'historique des rappels est conservé dans PostgreSQL
pour éviter les envois répétés lors des traitements
successifs.

### Données externes

Les données des sentiers de la CCN sont répliquées dans
`src/main/resources/ccn/trails.csv`.

Les prévisions météorologiques sont récupérées auprès
du service Open-Meteo.


## Développement sans Docker

Backend (JDK 21; base H2 en mémoire, courriels ignorés si aucun serveur SMTP) :

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)   # macOS
./gradlew bootRun
```

Frontend (Node 20+; relaie `/api` vers `localhost:8080`) :

```bash
cd frontend
npm install
npx ng serve      # http://localhost:4200
```

## Contrats Cucumber

```bash
./gradlew test
```

Les stubs du livrable 2 restent dans les sources de test (`src/test/kotlin/.../stubs`); les contrats n'utilisent ni Spring ni la base de données.

## Structure

```
src/main/kotlin/ca/cairn/carhms/
  domain/                 Couche domaine (aucune dépendance à Spring)
  application/            Commandes (usecases), DTO, interfaces des services extérieurs
  infrastructure/
    config/               Racine de composition (injection des façades et des commandes)
    persistence/          Entités JPA, dépôts et fabriques du domaine
    security/             Spring Security : connexion, déconnexion, rôles, BCrypt
    services/             Adaptateurs des services extérieurs (courriel, codes d'invitation, …)
    web/                  Contrôleurs REST (appellent seulement les commandes)
    seed/                 Données de démonstration
frontend/                 Application Angular 18 (Nginx en production)
docker-compose.yml        db, mailpit, backend, frontend
```

### Simulation d'une indisponibilité du service météorologique

Pour tester le comportement du système lorsque les prévisions
météorologiques sont indisponibles :

```bash
CARHMS_WEATHER_FORCE_FAILURE=true docker compose up -d backend
```

Lorsqu'une randonnée est prévue le lendemain et que son rappel
n'a pas encore été envoyé, le système transmet le courriel
sans prévisions météorologiques.

Les courriels peuvent être consultés dans Mailpit :
http://localhost:8025

Les traitements automatiques sont exécutés toutes les 60 secondes.
Ils peuvent également être déclenchés depuis l'espace administrateur.

Pour rétablir le fonctionnement normal :

```bash
CARHMS_WEATHER_FORCE_FAILURE=false docker compose up -d backend
```

La simulation est désactivée par défaut.
