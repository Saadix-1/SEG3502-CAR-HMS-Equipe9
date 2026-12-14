# CAR-HMS — Livrable 3 : Infrastructure et système complet

| | |
|---|---|
| **Équipe** | Équipe 9 |
| **Produit** | CAR-HMS — Système de gestion des événements de randonnée Cairn |
| **Livrable** | 3 — Infrastructure et système complet |
| **Cours** | SEG 3502 — Automne 2026 |
| **Professeur** | Kalonji Kalala |
| **Date** | 13 décembre 2026 |
| **Dépôt** | https://github.com/Saadix-1/SEG3502-CAR-HMS-Equipe9 |

| Membre | Nom d'utilisateur GitHub | Numéro d'étudiant |
|---|---|---|
| Saad Mehamdi | [Saadix-1](https://github.com/Saadix-1) | 300422358 |
| Priso Priso Paulin Arnold | [PaulinPrize](https://github.com/PaulinPrize) | 300415757 |

---

## 1. Résumé

Ce document justifie l'architecture du système CAR-HMS complet : l'infrastructure (interface Angular, API REST Spring Boot, persistance PostgreSQL, sécurité, services externes, déploiement Docker Compose) construite autour des couches domaine et application des livrables précédents. Il s'adresse au professeur, aux correcteurs et à l'équipe; il présente les hypothèses, les mécanismes qui satisfont les attributs de qualité, la conception de l'expérience utilisateur et la démonstration vidéo.

## 2. Équipe et rôles

| Membre | Tâches du livrable 3 | Part |
|---|---|---|
| Saad Mehamdi | Socle backend Spring Boot et racine de composition (injection des façades et des commandes); persistance JPA/PostgreSQL des sous-domaines `hikes`, `registrations` et `hikers` (dépôts et fabriques); sécurité : UC-03 Se connecter, UC-04 Se déconnecter, rôles, hachage BCrypt, fournisseur de l'utilisateur courant; adaptateurs du courriel (SMTP/Mailpit) et des codes d'invitation; contrôleurs REST de UC-01, UC-02, UC-05, UC-06; squelette Angular (navigation par rôle, session, gardes) et écrans Connexion, Randonnées, Devenir membre, Mes inscriptions; Docker Compose, Dockerfiles, README; sections 1 à 5 de ce document | 50 % |
| Priso Priso Paulin Arnold | Adaptateurs des données des sentiers de la CCN et du service météorologique; file de réessai des notifications et historique des rappels; planificateur (UC-08 Fermer une randonnée, UC-09 Envoyer un rappel) et déclenchement manuel; UC-12 Rapport d'utilisation des sentiers; contrôleurs REST et écrans Angular de UC-07, UC-08, UC-09, UC-10, UC-11, UC-12; maquette filaire et storyboards (section 6); vidéo de démonstration (section 8) | 50 % |

La déclaration relative à l'IA générative (section 7) et les références (section 9) sont rédigées par les deux membres.

## 3. Hypothèses

Les hypothèses des livrables 1 et 2 restent valides. Hypothèses et décisions ajoutées pour l'infrastructure :

- **A1 — Rôles.** Tout membre a le rôle `HIKER`. Le rôle `ORGANIZER` est accordé à la connexion si le certificat de chef de randonnée est valide à la date du jour. Le rôle `ADMIN` est une donnée de sécurité de l'infrastructure (colonne `admin` de la table `hikers`), absente du modèle du domaine. Un administrateur est aussi un membre du club.
- **A2 — Adhésion inactive.** Un membre dont l'adhésion est inactive ne peut pas se connecter (le compte est désactivé dans Spring Security), sauf un administrateur.
- **A3 — Codes d'invitation.** Les codes d'invitation émis par le club sont configurés dans `application.properties` (`carhms.invitation-codes`) et réutilisables (H2).
- **A4 — Courriel normalisé.** L'adresse courriel est convertie en minuscules à l'enregistrement; elle reste l'identifiant du randonneur (H4).
- **A5 — Mot de passe.** Le mot de passe compte au moins 8 caractères; il est haché avec BCrypt avant d'entrer dans le domaine.
- **A6 — Fuseau horaire.** L'heure du système est celle du conteneur backend (`TZ=America/Toronto`), injectée par un `java.time.Clock`.
- **A7 — Données de démonstration.** Au premier démarrage, si la base est vide, l'infrastructure crée les comptes de test et quelques randonnées par les façades du domaine (`DemoDataSeeder`). Les identifiants de sentiers (`LAC-PINK`, `KING`, `WOLF`, `LUSKVILLE`) correspondent à ceux des données de la CCN.


- **A8 — Données CCN.** Le système utilise une réplication locale partielle du catalogue des sentiers. Les identifiants sont propres à CAR-HMS. La période de mai à octobre constitue une approximation de la saison estivale. Les fermetures temporaires ne sont pas synchronisées automatiquement.
- **A9 — Météorologie.** Les prévisions sont obtenues auprès d'Open-Meteo. Si le service est indisponible, le rappel est envoyé sans prévisions météorologiques.
- **A10 — Planification.** Les traitements automatiques sont exécutés toutes les 60 secondes. Un administrateur peut également déclencher leur exécution depuis l'interface.
- **A11 — Historique des rappels.** Les randonnées ayant fait l'objet d'un rappel sont enregistrées dans PostgreSQL afin de limiter les envois répétés.
- **A12 — Rapports.** La période sélectionnée inclut les deux dates limites. Le rapport comptabilise les randonnées, les inscriptions confirmées aux randonnées non annulées et les randonnées annulées.
- **A13 — Exportation.** Le rapport peut être exporté au format PDF depuis le navigateur avec jsPDF.
- **A14 — Démonstration.** Des randonnées particulières permettent de vérifier la fermeture et l'envoi automatique des rappels sans attendre plusieurs jours.

**Modifications du domaine et de la couche application** (et justification) :

| Modification | Justification |
|---|---|
| `Hike.restore(...)` et `Registration.restore(...)` (méthodes de reconstitution) | Les dépôts doivent recréer un agrégat existant avec son statut, son historique et sa date d'annulation, que les constructeurs ne permettent pas de fixer directement. Les invariants restent protégés : les setters demeurent privés. |
| `RegistrationRepository.findByHiker` et `RegistrationFacade.activeRegistrationsOf` | Nécessaires à la vue « Mes inscriptions », qui permet au randonneur de choisir l'inscription à annuler (UC-06). |
| Nouvelle requête `ListMyRegistrations` / `ListMyRegistrationsImpl` et DTO `MyRegistration` | Les contrôleurs ne doivent jamais accéder aux façades ni aux dépôts : cette lecture passe donc par une commande de la couche application. |
| Stub `InMemoryRegistrationRepository.findByHiker` | Les stubs du livrable 2 restent dans les sources de test et doivent implémenter l'interface modifiée. |
| `HikeFacade.findByOrganizer` | Permet de consulter les randonnées appartenant à l'organisateur connecté. |
| `HikeFacade.findAllHikes` | Permet aux commandes de planification et de génération des rapports de consulter les randonnées. |
| `GetHikerProfile` | Permet de consulter le profil d'un randonneur sans exposer directement l'agrégat du domaine. |
| `ListOrganizedHikes` | Fournit les données nécessaires à l'écran de gestion des randonnées. |
| `ProcessScheduledHikes` | Coordonne les commandes de fermeture et d'envoi des rappels. |
| `GenerateTrailUsageReport` | Calcule les statistiques d'utilisation d'un sentier sur une période donnée. |
| `TrailUsageReport` et `TrailUsageReportQuery` | Transportent les paramètres et les résultats du rapport sans exposer les entités du domaine. |

## 4. Justification architecturale

### 4.1 Architecture propre

```mermaid
flowchart LR
    subgraph Infrastructure
        WEB["web<br/>(contrôleurs REST)"]
        SEC["security<br/>(Spring Security)"]
        PER["persistence<br/>(JPA : dépôts, fabriques)"]
        SRV["services<br/>(SMTP, CCN, météo, …)"]
        CFG["config<br/>(racine de composition)"]
    end
    subgraph Application
        UC["usecases<br/>(commandes)"]
        AS["services<br/>(interfaces)"]
    end
    subgraph Domaine
        FAC["façades"]
        AGG["agrégats, objets-valeurs,<br/>événements"]
        REP["interfaces des dépôts<br/>et des fabriques"]
    end
    WEB --> UC
    UC --> FAC
    UC --> AS
    FAC --> AGG
    FAC --> REP
    PER -. implémente .-> REP
    SRV -. implémente .-> AS
    SEC -. implémente .-> AS
    CFG -. injecte .-> UC
    CFG -. injecte .-> FAC
```

- Les dépendances pointent vers l'intérieur : `domain` et `application` n'importent ni Spring ni JPA. Les dépôts, les fabriques et les services extérieurs sont des interfaces définies dans ces couches et implémentées par des adaptateurs de `infrastructure`.
- `DomainConfig` et `PrisoUseCaseConfig` (racine de composition) construit les façades et les commandes avec leurs dépendances (inversion et injection des dépendances).
- Les contrôleurs de `infrastructure.web` n'appellent que les commandes; ils ne touchent jamais aux dépôts ni aux façades. Chaque commande s'exécute dans une transaction (`TransactionTemplate`).
- Le modèle de persistance (entités JPA) est distinct du modèle du domaine : les adaptateurs traduisent entre les deux. Les contrats Cucumber continuent de s'exécuter avec les stubs du livrable 2, sans Spring ni base de données.

### 4.2 Attributs de qualité

| Attribut de qualité | Mécanisme dans l'architecture |
|---|---|
| **Authentification** (UC-03, UC-04) | Spring Security, authentification par courriel et mot de passe (`AuthController`, `DaoAuthenticationProvider`). Session côté serveur : cookie `JSESSIONID` `HttpOnly` et `SameSite=Lax`, nouvel identifiant de session après la connexion (protection contre la fixation de session), expiration après 30 minutes d'inactivité. La déconnexion invalide la session et efface le cookie. |
| **Autorisation** | Règles par URL dans `SecurityConfig` : seules la consultation des randonnées ouvertes, la connexion et l'enregistrement avec code d'invitation sont publics; créer ou annuler une randonnée exige `ORGANIZER`; `/api/admin/**` exige `ADMIN`; le reste de l'API exige une session. Les commandes vérifient aussi l'acteur courant (`CurrentUserProvider`) : par exemple, seul l'organisateur d'une randonnée peut l'annuler. Le frontend masque les liens et protège les routes selon le rôle (gardes Angular), sans s'y fier pour la sécurité. |
| **Stockage sécurisé des mots de passe** (H4) | `BCryptPasswordEncoderAdapter` implémente le service `PasswordEncoder` de la couche application : hachage BCrypt avec sel aléatoire. Le mot de passe en clair n'est jamais stocké ni renvoyé. |
| **Confidentialité des informations des randonneurs** | L'API n'expose jamais l'entité `Hiker` : les réponses sont des DTO limités (par exemple, `HikeSummary` ne contient que le nom de l'organisateur). Les coordonnées et la personne-ressource ne sont accessibles qu'au randonneur lui-même et aux administrateurs (UC-07). La base PostgreSQL n'est pas exposée hors du réseau Docker. Les messages d'erreur ne révèlent pas si un courriel existe à la connexion. |
| **Indisponibilité du service de courriel** (H6) | L'adaptateur SMTP utilise des délais courts (2 s). Les commandes interceptent l'échec : l'inscription, la promotion ou l'annulation reste enregistrée, et l'avis est mis en file de réessai. |
| **Indisponibilité du service météorologique** | L'adaptateur OpenMeteoAdapter interroge Open-Meteo avec des délais d'attente limités. En cas d'échec, SendHikeReminderImpl envoie le rappel avec un message indiquant que les prévisions sont indisponibles. |
| **Indisponibilité des données de la CCN** | CcnTrailAdapter utilise une réplication locale partielle des données des sentiers. La consultation ne dépend donc pas de la disponibilité du site de la CCN. |
| **Intégrité des données** | Chaque commande s'exécute dans une transaction : si une règle métier échoue (`DomainRuleViolation`), toutes les modifications sont annulées et l'API répond 400 avec un message lisible. |
| **Maintenabilité et testabilité** | Architecture propre (section 4.1). Les 31 scénarios Cucumber s'exécutent avec `./gradlew test` sans infrastructure. |

### 4.3 Concurrence et déploiement

**Style : application monopage (SPA, client riche) avec API REST sans rendu côté serveur.** Le client Angular s'exécute dans le navigateur et gère la navigation, l'état de l'interface et l'affichage selon le rôle; le backend Spring Boot expose les commandes de l'application en JSON. Justification :

- Le cahier des charges impose Angular et Kotlin/Spring Boot; une SPA sépare nettement l'interface de l'API, ce qui respecte l'architecture propre (le frontend n'est qu'un adaptateur de plus).
- L'interface est réactive : filtres, inscription ou annulation sans rechargement de page.
- Le backend est sans état d'affichage; la seule donnée de session est le contexte de sécurité. Chaque requête est traitée par un fil du serveur Tomcat dans sa propre transaction; la cohérence entre requêtes concurrentes est assurée par la base de données.
- Nginx sert l'application et relaie `/api` vers le backend : le navigateur ne voit qu'une seule origine, donc le cookie de session fonctionne sans CORS.

**Diagramme de déploiement (Docker Compose)**

```mermaid
flowchart LR
    U(["Navigateur"])
    subgraph Hote["Hôte Docker"]
        subgraph Reseau["Réseau Docker car-hms_default"]
            FE["frontend<br/>nginx:alpine<br/>Angular compilé<br/>port 80"]
            BE["backend<br/>eclipse-temurin:21-jre<br/>Spring Boot<br/>port 8080"]
            DB[("db<br/>postgres:16-alpine<br/>port 5432<br/>volume carhms-data")]
            MP["mailpit<br/>SMTP 1025<br/>Web 8025"]
        end
    end
    EXT["Open-Meteo<br/>Service météorologique"]
    U -- "HTTP :4200" --> FE
    FE -- "HTTP /api → :8080" --> BE
    BE -- "JDBC :5432" --> DB
    BE -- "SMTP :1025" --> MP
    BE -- "HTTPS" --> EXT
    U -. "HTTP :8025 (courriels de test)" .-> MP
```

| Conteneur | Image | Rôle | Ports publiés |
|---|---|---|---|
| `frontend` | construite depuis `frontend/Dockerfile` (Node 20 → Nginx) | Sert l'application Angular et relaie `/api` | 4200 → 80 |
| `backend` | construite depuis `Dockerfile` (JDK 21 → JRE 21) | API REST Spring Boot | 8080 |
| `db` | `postgres:16-alpine` | Persistance (volume `carhms-data`) | aucun |
| `mailpit` | `axllent/mailpit` | Serveur SMTP de test et boîte de réception web | 8025 |


### 4.4 Traitements automatiques

Le planificateur `HikeScheduler` utilise le mécanisme
`@Scheduled` de Spring Boot. Il déclenche la commande
`ProcessScheduledHikes` toutes les 60 secondes.

La commande consulte les randonnées non annulées et
exécute les opérations suivantes :

- Fermer les inscriptions lorsque leur date limite est atteinte.
- Envoyer un rappel aux randonneurs concernés la veille du départ.
- Consulter les prévisions météorologiques auprès d'Open-Meteo.
- Envoyer le rappel sans prévisions lorsque le service météo échoue.
- Enregistrer l'envoi dans l'historique des rappels.

L'administrateur peut également déclencher ces traitements
depuis son écran de gestion.

```mermaid
flowchart TD
    A["Planificateur Spring"] --> C["ProcessScheduledHikes"]
    B["Déclenchement administrateur"] --> A
    C --> D["Consulter les randonnées"]
    D --> E{"Randonnée annulée ?"}
    E -- Oui --> F["Ignorer"]
    E -- Non --> G["CloseHike"]
    G --> H["SendHikeReminder"]
    H --> I{"Rappel nécessaire ?"}
    I -- Non --> F
    I -- Oui --> J["Consulter Open-Meteo"]
    J --> K{"Prévisions disponibles ?"}
    K -- Oui --> L["Rappel avec météo"]
    K -- Non --> M["Rappel sans météo"]
    L --> N["Envoi SMTP"]
    M --> N
    N --> O["Historique PostgreSQL"]
```

### 4.5 Limites techniques

La réplication des données de la CCN est partielle et
ne représente pas les fermetures temporaires en temps réel.

Les coordonnées utilisées pour les prévisions météorologiques
sont approximatives pour le parc de la Gatineau.

La file de réessai des notifications est conservée en mémoire.
Les notifications en attente peuvent donc être perdues lors
d'un redémarrage du backend.

L'historique des rappels limite les doublons entre les
exécutions normales. Un échec partiel de l'envoi SMTP
peut néanmoins provoquer un nouvel envoi lors d'un réessai.

Le déploiement Docker présenté est destiné à la démonstration
locale. Une mise en production nécessiterait notamment HTTPS,
une révision de la protection CSRF et une mise à jour des
dépendances présentant des vulnérabilités.


## 5. API REST

| Méthode et chemin | Cas | Accès |
|---|---|---|
| `POST /api/auth/login` | UC-03 Se connecter | public |
| `POST /api/auth/logout` | UC-04 Se déconnecter | session |
| `GET /api/auth/me` | Session courante | session |
| `GET /api/hikes?trailName=&date=&difficulty=` | UC-01 Parcourir les randonnées | public |
| `POST /api/hikers` | UC-02 Enregistrer un randonneur | public (code d'invitation) |
| `POST /api/hikes/{id}/registrations` | UC-05 S'inscrire à une randonnée | randonneur |
| `DELETE /api/hikes/{id}/registrations/me` | UC-06 Annuler une inscription | randonneur |
| `GET /api/me/registrations` | Mes inscriptions | randonneur |
| `GET /api/me/profile` | UC-07 Consulter son profil | randonneur |
| `PUT /api/me/profile` | UC-07 Modifier son profil | randonneur |
| `GET /api/admin/hikers/{email}` | UC-07 Consulter un membre | administrateur |
| `PUT /api/admin/hikers/{email}` | UC-07 Modifier un membre ou approuver un organisateur | administrateur |
| `POST /api/admin/scheduler/run` | UC-08 et UC-09 Déclencher les traitements automatiques | administrateur |
| `GET /api/me/organized-hikes` | Consulter ses randonnées organisées | organisateur |
| `POST /api/hikes` | UC-10 Créer une randonnée | organisateur |
| `POST /api/hikes/{hikeId}/cancellation` | UC-11 Annuler une randonnée | organisateur |
| `GET /api/admin/reports/trail-usage?trailId=&startDate=&endDate=` | UC-12 Générer un rapport | administrateur |

## 6. Conception de l'expérience utilisateur

L'interface de CAR-HMS adapte la navigation et les
fonctionnalités au rôle de l'utilisateur connecté.

### 6.1 Maquettes filaires

#### 6.1.1 Écran de connexion

```mermaid
%%{init: {'theme': 'neutral'}}%%
flowchart TB
    subgraph PAGE["CAR-HMS — Connexion"]
        NAV["CAR-HMS | Randonnées | Devenir membre"]
        subgraph FORM["Se connecter"]
            EMAIL["Courriel : __________________"]
            PASS["Mot de passe : ______________"]
            BTN["Se connecter"]
            EMAIL ~~~ PASS
            PASS ~~~ BTN
        end
        NAV ~~~ FORM
    end
    style PAGE fill:#ffffff,stroke:#555555,color:#222222
    style FORM fill:#ffffff,stroke:#888888,color:#222222
    style BTN fill:#e2e8e4,stroke:#555555,color:#222222
```

Cette interface permet au membre de saisir ses
identifiants afin d'accéder aux fonctionnalités
associées à son rôle.

#### 6.1.2 Écran des randonnées

```mermaid
%%{init: {'theme': 'neutral'}}%%
flowchart TB
    subgraph PAGE["CAR-HMS — Randonnées"]
        NAV["Randonnées | Mes inscriptions | Mon profil | Déconnexion"]
        TITLE["Randonnées disponibles"]
        subgraph FILTERS["Filtres"]
            direction LR
            F1["Sentier"]
            F2["Date"]
            F3["Difficulté"]
            F4["Rechercher"]
        end
        subgraph LIST["Résultats"]
            direction LR
            subgraph CARD1["Randonnée 1"]
                T1["Nom du sentier"]
                D1["Date et difficulté"]
                P1["Places disponibles"]
                B1["S'inscrire"]
                T1 ~~~ D1
                D1 ~~~ P1
                P1 ~~~ B1
            end
            subgraph CARD2["Randonnée 2"]
                T2["Nom du sentier"]
                D2["Date et difficulté"]
                P2["Places disponibles"]
                B2["S'inscrire"]
                T2 ~~~ D2
                D2 ~~~ P2
                P2 ~~~ B2
            end
        end
        NAV ~~~ TITLE
        TITLE ~~~ FILTERS
        FILTERS ~~~ LIST
    end
    style PAGE fill:#ffffff,stroke:#555555,color:#222222
    style FILTERS fill:#ffffff,stroke:#888888,color:#222222
    style LIST fill:#ffffff,stroke:#888888,color:#222222
    style CARD1 fill:#ffffff,stroke:#888888,color:#222222
    style CARD2 fill:#ffffff,stroke:#888888,color:#222222
```

Le randonneur peut filtrer les événements disponibles,
consulter leurs caractéristiques et demander une inscription.

#### 6.1.3 Écran de l'organisateur

```mermaid
%%{init: {'theme': 'neutral'}}%%
flowchart TB
    subgraph PAGE["CAR-HMS — Organisateur"]
        NAV["Randonnées | Mes inscriptions | Mon profil | Organiser | Déconnexion"]
        subgraph FORM["Créer une randonnée"]
            A["Titre"]
            B["Description"]
            C["Sentier"]
            subgraph ROW1["Planification"]
                direction LR
                D["Date et heure"]
                E["Date limite d'inscription"]
            end
            subgraph ROW2["Caractéristiques"]
                direction LR
                F["Durée en minutes"]
                G["Capacité maximale"]
            end
            H["Créer la randonnée"]
            A ~~~ B
            B ~~~ C
            C ~~~ ROW1
            ROW1 ~~~ ROW2
            ROW2 ~~~ H
        end
        subgraph LIST["Mes randonnées organisées"]
            I["Titre | Sentier | Date | Statut"]
            J["Motif d'annulation"]
            K["Annuler la randonnée"]
            I ~~~ J
            J ~~~ K
        end
        NAV ~~~ FORM
        FORM ~~~ LIST
    end
    style PAGE fill:#ffffff,stroke:#555555,color:#222222
    style FORM fill:#ffffff,stroke:#888888,color:#222222
    style LIST fill:#ffffff,stroke:#888888,color:#222222
```

L'organisateur dispose d'un formulaire de création
et d'une liste de ses propres randonnées. Il peut
également annuler une randonnée en indiquant un motif.

### 6.2 Storyboards

#### 6.2.1 UC-03 — Se connecter

```mermaid
%%{init: {'theme': 'neutral'}}%%
flowchart TD
    A["Vue publique des randonnées"]
    B["Écran de connexion"]
    C["Saisir le courriel et le mot de passe"]
    D{"Identifiants valides ?"}
    E["Session ouverte"]
    F["Navigation adaptée au rôle"]
    G["Message d'erreur"]

    A -->|Se connecter| B
    B --> C
    C -->|Valider| D
    D -->|Oui| E
    E --> F
    D -->|Non| G
    G --> B
```

Le membre accède au formulaire de connexion.
Si ses identifiants sont valides, une session
est créée et les fonctionnalités autorisées
deviennent accessibles.

#### 6.2.2 UC-04 — Se déconnecter

```mermaid
%%{init: {'theme': 'neutral'}}%%
flowchart TD
    A["Interface du membre connecté"]
    B["Sélectionner Se déconnecter"]
    C["Invalidation de la session"]
    D["Interface publique"]
    E["Fonctionnalités privées inaccessibles"]

    A --> B
    B --> C
    C --> D
    D --> E
```

La déconnexion met fin à la session du membre.
Les fonctionnalités nécessitant une authentification
ne sont plus accessibles.

#### 6.2.3 UC-10 — Créer une randonnée

```mermaid
%%{init: {'theme': 'neutral'}}%%
flowchart TD
    A["Organisateur connecté"]
    B["Écran Organiser"]
    C["Formulaire de création"]
    D["Saisir les caractéristiques de la randonnée"]
    E{"Règles métier respectées ?"}
    F["Randonnée créée"]
    G["Liste des randonnées actualisée"]
    H["Message d'erreur"]

    A --> B
    B --> C
    C --> D
    D -->|Créer| E
    E -->|Oui| F
    F --> G
    E -->|Non| H
    H --> C
```

L'organisateur sélectionne un sentier et renseigne
les informations de la randonnée. Le système vérifie
les règles métier avant d'enregistrer l'événement.

#### 6.2.4 UC-05 — S'inscrire à une randonnée

```mermaid
%%{init: {'theme': 'neutral'}}%%
flowchart TD
    A["Randonneur connecté"]
    B["Liste des randonnées"]
    C["Sélectionner une randonnée"]
    D["Cliquer sur S'inscrire"]
    E{"Inscription autorisée ?"}
    F{"Places disponibles ?"}
    G["Inscription confirmée"]
    H["Inscription en liste d'attente"]
    I["Vue Mes inscriptions"]
    J["Message d'erreur"]

    A --> B
    B --> C
    C --> D
    D --> E
    E -->|Oui| F
    E -->|Non| J
    F -->|Oui| G
    F -->|Non| H
    G --> I
    H --> I
    J --> B
```

Le randonneur sélectionne une randonnée disponible.
Selon les règles métier et la capacité de l'événement,
son inscription est confirmée ou placée en liste d'attente.

Les maquettes et les storyboards sont des représentations
schématiques des interfaces et des parcours utilisateurs.
Ils ont été réalisés à partir de l'application avec
l'assistance de ChatGPT.

## 7. Déclaration relative à l'IA générative

> **À relire et compléter par les deux membres** (voir https://llm-guidelines.org/guidelines/declare-usage/).

| Outil | Parties concernées | Tâches | Vérification |
|---|---|---|---|
| Claude (Anthropic), modèle Claude Opus 5.5, décembre 2026 | Infrastructure de Saad : `infrastructure/config`, `persistence`, `security`, `services`, `web`, `seed`; frontend Angular (squelette et écrans de Saad); Docker Compose et Dockerfiles; ébauche des sections 1 à 5 | Génération d'une première version du code et du texte à partir de nos livrables 1 et 2 et de l'énoncé | Compilation, exécution des contrats Cucumber (`./gradlew test`), build Angular, essais manuels de chaque cas dans l'application déployée avec Docker Compose, relecture du code et du texte par l'équipe |
| ChatGPT (OpenAI), GPT-6.2, décembre 2026 | UC-07 à UC-12, adaptateurs CCN et météo, planificateur, interfaces Angular, export PDF et documentation | Assistance à la conception, génération et correction du code, préparation des tests Cucumber, commandes de déploiement et rédaction de la documentation | Compilation Kotlin et Angular, 31 scénarios Cucumber réussis, essais manuels, vérification des journaux Docker et relecture du code. Les validations restantes sont effectuées avant la remise. |

## 8. Démonstration

> **À compléter** : lien vers la vidéo (environ 10 minutes, tous les cas d'utilisation, et le comportement lorsque le service météorologique est injoignable).

## 9. Références

- Kalala, K. (2026). *CAR-Req-01 : Document des exigences initiales du CAR-HMS*. Université d'Ottawa.
- Kalala, K. (2026). *SEG 3502 — Livrable 3 : Infrastructure et système complet* (énoncé).
- Équipe 9 (2026). *CAR-HMS — Livrables 1 et 2*.
- SEG3102-Fall2026. *auction-system-spring-mvc*. GitHub. https://github.com/SEG3102-Fall2026/auction-system-spring-mvc
- Martin, R. C. (2017). *Clean Architecture: A Craftsman's Guide to Software Structure and Design*. Prentice Hall.
- Spring. *Spring Boot*, *Spring Security* et *Spring Data JPA Reference Documentation*. https://docs.spring.io/
- Angular. *Angular Documentation*. https://angular.dev/
- Docker. *Docker Compose documentation*. https://docs.docker.com/compose/
- Mailpit. https://mailpit.axllent.org/

- Commission de la capitale nationale (CCN). *Randonnée pédestre dans le parc de la Gatineau*. https://ncc-ccn.gc.ca/places/hiking-and-walking-gatineau-park
- Open-Meteo. *Weather Forecast API*. https://open-meteo.com/en/docs
- jsPDF. *Documentation*. https://github.com/parallax/jsPDF
