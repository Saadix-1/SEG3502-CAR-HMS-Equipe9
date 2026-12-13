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

**Modifications du domaine et de la couche application** (et justification) :

| Modification | Justification |
|---|---|
| `Hike.restore(...)` et `Registration.restore(...)` (méthodes de reconstitution) | Les dépôts doivent recréer un agrégat existant avec son statut, son historique et sa date d'annulation, que les constructeurs ne permettent pas de fixer directement. Les invariants restent protégés : les setters demeurent privés. |
| `RegistrationRepository.findByHiker` et `RegistrationFacade.activeRegistrationsOf` | Nécessaires à la vue « Mes inscriptions », qui permet au randonneur de choisir l'inscription à annuler (UC-06). |
| Nouvelle requête `ListMyRegistrations` / `ListMyRegistrationsImpl` et DTO `MyRegistration` | Les contrôleurs ne doivent jamais accéder aux façades ni aux dépôts : cette lecture passe donc par une commande de la couche application. |
| Stub `InMemoryRegistrationRepository.findByHiker` | Les stubs du livrable 2 restent dans les sources de test et doivent implémenter l'interface modifiée. |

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
- `DomainConfig` (racine de composition) construit les façades et les commandes avec leurs dépendances (inversion et injection des dépendances).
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
| **Indisponibilité du service météorologique** | *À compléter par Priso* : le rappel est envoyé sans l'alerte météo (UC-09). |
| **Indisponibilité des données de la CCN** | *À compléter par Priso* : réplication locale des données des sentiers. |
| **Intégrité des données** | Chaque commande s'exécute dans une transaction : si une règle métier échoue (`DomainRuleViolation`), toutes les modifications sont annulées et l'API répond 400 avec un message lisible. |
| **Maintenabilité et testabilité** | Architecture propre (section 4.1). Les 9 contrats Cucumber s'exécutent avec `./gradlew test` sans infrastructure. |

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
    EXT["Services externes<br/>(données CCN, météo)"]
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
| *À compléter par Priso* | UC-07 à UC-12, déclenchements manuels | |

## 6. Conception de l'expérience utilisateur

> **À compléter par Priso.** Maquette filaire (composants et disposition) et storyboards du flux des vues pour Connexion, Déconnexion, Créer une randonnée et S'inscrire à une randonnée. Images à placer dans `docs/images/` et à lier ici.

Écrans déjà réalisés : barre de navigation adaptée au rôle (Randonnées, Mes inscriptions, Mon profil, Organiser, Administration, Se connecter ou Se déconnecter), Connexion, Randonnées (filtres et cartes avec places restantes et bouton S'inscrire), Devenir membre, Mes inscriptions.

## 7. Déclaration relative à l'IA générative

> **À relire et compléter par les deux membres** (voir https://llm-guidelines.org/guidelines/declare-usage/).

| Outil | Parties concernées | Tâches | Vérification |
|---|---|---|---|
| Claude (Anthropic), modèle Claude Opus 5.5, décembre 2026 | Infrastructure de Saad : `infrastructure/config`, `persistence`, `security`, `services`, `web`, `seed`; frontend Angular (squelette et écrans de Saad); Docker Compose et Dockerfiles; ébauche des sections 1 à 5 | Génération d'une première version du code et du texte à partir de nos livrables 1 et 2 et de l'énoncé | Compilation, exécution des contrats Cucumber (`./gradlew test`), build Angular, essais manuels de chaque cas dans l'application déployée avec Docker Compose, relecture du code et du texte par l'équipe |
| *À compléter par Priso* | | | |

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
