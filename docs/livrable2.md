# CAR-HMS — Livrable 2 : Domaine

| | |
|---|---|
| **Équipe** | Équipe 9 |
| **Produit** | CAR-HMS — Système de gestion des événements de randonnée Cairn |
| **Livrable** | 2 — Domaine |
| **Cours** | SEG 3502 — Automne 2026 |
| **Professeur** | Kalonji Kalala |
| **Date** | 4 décembre 2026 |
| **Dépôt** | https://github.com/Saadix-1/SEG3502-CAR-HMS-Equipe9 |

| Membre | Nom d'utilisateur GitHub | Numéro d'étudiant |
|---|---|---|
| Saad Mehamdi | [Saadix-1](https://github.com/Saadix-1) | 300422358 |
| Priso Priso Paulin Arnold | [PaulinPrize](https://github.com/PaulinPrize) | 300415757 |

---

## 1. Sommaire exécutif

Ce document présente la conception tactique du domaine de CAR-HMS : le modèle du domaine de chaque sous-domaine et la réalisation des cas d'utilisation sous forme de collaborations d'objets du domaine. Il s'adresse au professeur, aux correcteurs et à l'équipe de développement. Le code correspondant (domaine, implémentations des commandes et contrats Cucumber exécutables) se trouve dans le dépôt et s'exécute avec `./gradlew test`.

## 2. Équipe et rôles

| Membre | Sous-domaines | Cas d'utilisation | Tâches | Part |
|---|---|---|---|---|
| Saad Mehamdi | Gestion des randonnées (`hikes`), Gestion des inscriptions (`registrations`) | UC-01, UC-02, UC-05, UC-06 | Modèles du domaine de ses sous-domaines; diagrammes de séquence niveaux 1 et 2 de ses 4 cas; façades, fabriques, dépôts, services et événements du domaine; implémentations des commandes; définitions d'étapes et stubs; configuration Gradle/Cucumber commune | 50 % |
| Priso Priso Paulin Arnold | Gestion des randonneurs (`hikers`), Gestion des sentiers (`trails`), Notifications et rappels (`notifications`) | UC-07, UC-08, UC-09, UC-10, UC-11 | Modèles du domaine de ses sous-domaines; diagrammes de séquence niveaux 1 et 2 de ses 5 cas; façades, fabriques, dépôts, services et événements du domaine; implémentations des commandes; définitions d'étapes et stubs | 50 % |

La base minimale du sous-domaine `hikers` (entité `Hiker`, fabrique, dépôt et façade) a été créée par Saad, car UC-02 et UC-05 en dépendent. Priso la complète pour UC-07 et la certification des organisateurs.

## 3. Hypothèses et décisions de conception

Les hypothèses H1 à H8 du livrable 1 restent valides. Décisions ajoutées pendant la conception tactique :

- **D1 — Références entre agrégats par id.** `Hike` référence l'organisateur par `organizerId` (courriel, H4). `Registration` référence la randonnée et le randonneur par `hikeId` et `hikerId`.
- **D2 — Copie des informations du sentier.** `Hike` conserve un objet-valeur `TrailInfo` (id, nom et difficulté du sentier) copié au moment de la création. Le catalogue (UC-01) n'interroge donc pas le sous-domaine `trails`, et une randonnée garde la difficulté validée à sa création même si les données de la CCN changent.
- **D3 — Inscription comme agrégat distinct.** `Registration` est un agrégat séparé de `Hike` pour éviter un agrégat trop gros et les conflits d'accès concurrents. La capacité et la liste d'attente sont calculées par le service de domaine `WaitlistService` à partir des inscriptions d'une randonnée.
- **D4 — Statut « complète » géré par la couche application.** Après une inscription confirmée qui atteint la capacité, `SignUpForHikeImpl` appelle `HikeFacade.markFull`. Après une annulation qui libère une place sans promotion, `CancelSignUpImpl` appelle `HikeFacade.reopen`. Chaque façade ne modifie que son propre agrégat.
- **D5 — Historique des transitions.** `Hike` contient une liste d'objets-valeurs `StatusTransition` (de, vers, quand, par qui). Les transitions automatiques sont attribuées à l'acteur `SYSTEME` (bonus 3 du livrable 1).
- **D6 — Correspondance des niveaux (H1).** `Difficulty` (facile, modéré, difficile, très difficile) et `SkillLevel` (débutant, intermédiaire, avancé, expert) ont chacun un rang de 1 à 4. Un randonneur est admissible si le rang de la difficulté est inférieur ou égal au rang de son habileté.
- **D7 — Réponse de UC-05.** `signUpForHike` retourne `CONFIRMEE` ou `EN_ATTENTE:<rang>`, ce qui permet de communiquer la position en liste d'attente.
- **D8 — Rangs de la liste d'attente.** Lorsqu'un randonneur en attente est promu ou se retire, les randonneurs suivants avancent d'un rang.
- **D9 — Échec du courriel (H6).** Les implémentations des commandes interceptent l'échec du service de courriel : la modification du domaine (inscription, promotion) est conservée.
- **D10 — Services extérieurs.** `EmailService`, `InvitationCodeService` (H2) et `PasswordEncoder` (H4) sont des interfaces du paquetage `application.services`. L'heure courante est injectée par un `java.time.Clock` pour rendre les règles de date testables.
- **D11 — Événements de domaine.** Chaque changement d'état d'une postcondition émet un événement par l'interface `DomainEventEmitter` : `HikerRegistered`, `HikerSignedUp`, `HikerWaitlisted`, `HikeBecameFull`, `HikeReopened`, `RegistrationCancelled`, `WaitlistedHikerPromoted` (et `HikeCreated`, `HikeClosed`, `HikeCancelled` pour les cas de Priso), ainsi que `HikerContactUpdated`, `HikerMembershipUpdated` et `OrganizerApproved` pour UC-07.

## 4. Modèle du domaine

Légende : `<<AggregateRoot>>` entité racine d'agrégat, `<<Entity>>` entité, `<<ValueObject>>` objet-valeur. Les losanges (`o--`) sont des agrégations UML à l'intérieur d'un agrégat; les attributs `...Id` sont des références par id vers un autre agrégat.

### 4.1 Gestion des randonnées (`hikes`) — Saad

```mermaid
classDiagram
    direction LR
    class Hike {
        <<AggregateRoot>>
        id: String
        organizerId: HikerId
        title: String
        description: String
        status: HikeStatus
        acceptsSignUps(now) Boolean
        isBeforeDeadline(now) Boolean
        markFull(at, by)
        reopen(at, by)
        close(at, by)
        cancel(now, at, by)
    }
    class TrailInfo {
        <<ValueObject>>
        trailId: TrailId
        trailName: String
        difficulty: Difficulty
    }
    class HikeSchedule {
        <<ValueObject>>
        start: LocalDateTime
        durationMinutes: Int
        registrationDeadline: LocalDateTime
    }
    class Capacity {
        <<ValueObject>>
        max: Int
    }
    class StatusTransition {
        <<ValueObject>>
        from: HikeStatus
        to: HikeStatus
        at: Instant
        by: String
    }
    class HikeStatus {
        <<enumeration>>
        OUVERTE
        COMPLETE
        FERMEE
        ANNULEE
    }
    class Difficulty {
        <<enumeration>>
        FACILE
        MODERE
        DIFFICILE
        TRES_DIFFICILE
    }
    Hike "1" o-- "1" TrailInfo : trail
    Hike "1" o-- "1" HikeSchedule : schedule
    Hike "1" o-- "1" Capacity : capacity
    Hike "1" o-- "1..*" StatusTransition : history
    Hike --> HikeStatus
    TrailInfo --> Difficulty
```

Agrégat **Randonnée** (racine `Hike`). `organizerId` référence l'agrégat `Hiker` (sous-domaine `hikers`) et `trailId` le sentier (sous-domaine `trails`). Service de domaine : `HikeCatalog` (sélection et tri des randonnées ouvertes). Fabrique `HikeFactory`, dépôt `HikeRepository`, façade `HikeFacade`.

### 4.2 Gestion des inscriptions (`registrations`) — Saad

```mermaid
classDiagram
    direction LR
    class Registration {
        <<AggregateRoot>>
        id: String
        hikeId: HikeId
        hikerId: HikerId
        status: RegistrationStatus
        registeredAt: Instant
        cancelledAt: Instant
        cancel(at)
        promote()
        moveUpInWaitlist()
    }
    class WaitlistPosition {
        <<ValueObject>>
        rank: Int
    }
    class RegistrationStatus {
        <<enumeration>>
        CONFIRMEE
        EN_ATTENTE
        ANNULEE
    }
    class WaitlistService {
        <<DomainService>>
        confirmedCount(registrations) Int
        hasFreePlace(registrations, capacity) Boolean
        nextPosition(registrations) WaitlistPosition
        firstInLine(registrations) Registration
    }
    Registration "1" o-- "0..1" WaitlistPosition : waitlistPosition
    Registration --> RegistrationStatus
    WaitlistService ..> Registration
```

Agrégat **Inscription** (racine `Registration`). `hikeId` référence l'agrégat `Hike` et `hikerId` l'agrégat `Hiker` : une randonnée a 0..* inscriptions et un randonneur a 0..* inscriptions, chacune ne visant qu'une randonnée (1) et un randonneur (1). Fabrique `RegistrationFactory`, dépôt `RegistrationRepository`, façade `RegistrationFacade`.

### 4.3 Gestion des randonneurs (`hikers`) — Priso

```mermaid
classDiagram
direction LR
class Hiker {
 <<AggregateRoot>>
 id: String
 fullName: String
 phone: String
 address: String
 birthDate: LocalDate
 passwordHash: String
 organizerLevel: String
 hasActiveMembership: Boolean
 updateContactInfo(fullName, phone, address, emergencyContact)
 updateMembershipStatus(status)
 approveOrganizer(certificate)
 isMinorOn(date) Boolean
}
class EmergencyContact {
 <<ValueObject>>
 name: String
 phone: String
}
class Waiver {
 <<ValueObject>>
 acceptedAt: Instant
 guardianName: String
}
class OrganizerCertificate {
 <<ValueObject>>
 number: String
 issueDate: LocalDate
 expiryDate: LocalDate
 organizerLevel: String
 isValidOn(date) Boolean
}
class SkillLevel {
 <<enumeration>>
 DEBUTANT
 INTERMEDIAIRE
 AVANCE
 EXPERT
}
class MembershipStatus {
 <<enumeration>>
 ACTIVE
 INACTIVE
}
class HikerRepository {
 <<interface>>
 save(hiker)
 findById(hikerId)
 existsById(hikerId) Boolean
}
class HikerFactory {
 <<interface>>
 createHiker(data) Hiker
}
class HikerFacade {
 <<interface>>
 registerHiker(...)
 getHiker(hikerId) Hiker
 findHiker(hikerId)
 updateHiker(hikerId, fullName, phone, address, emergencyContact, membershipStatus, certificate)
}
class HikerFacadeImpl
class HikerContactUpdated {
 hikerId: String
 occurredAt: Instant
}
class HikerMembershipUpdated {
 hikerId: String
 status: MembershipStatus
 occurredAt: Instant
}
class OrganizerApproved {
 hikerId: String
 certificateNumber: String
 occurredAt: Instant
}
HikerFacadeImpl ..|> HikerFacade
HikerFacadeImpl --> HikerRepository
HikerFacadeImpl --> HikerFactory
HikerFacadeImpl ..> HikerContactUpdated
HikerFacadeImpl ..> HikerMembershipUpdated
HikerFacadeImpl ..> OrganizerApproved
Hiker "1" o-- "1" EmergencyContact
Hiker "1" o-- "1" Waiver
Hiker "1" o-- "0..1" OrganizerCertificate
Hiker --> SkillLevel
Hiker --> MembershipStatus
HikerRepository ..> Hiker
HikerFactory ..> Hiker
HikerFacade ..> Hiker
```

Le courriel identifie le randonneur. Le niveau d'organisateur est dérivé du certificat facultatif. Les rôles HIKER et ADMIN sont portés par CurrentActor dans la couche application, et non par Hiker. UC-07 délègue les modifications à HikerFacade, dont l’implémentation sauvegarde le randonneur et émet les événements correspondant aux changements effectifs.

### 4.4 Gestion des sentiers (`trails`) — Priso

```mermaid
classDiagram
direction LR
class TrailAvailabilityService {
 <<interface>>
 findTrail(trailId) TrailInfo
 isCcnAuthorized(trailId) Boolean
 isOpen(trailId, date) Boolean
}
class TrailInfo {
 <<ValueObject>>
 trailId: String
 trailName: String
 difficulty: Difficulty
}
class Difficulty {
 <<enumeration>>
 FACILE
 MODERE
 DIFFICILE
 TRES_DIFFICILE
}
class CreateHikeImpl
CreateHikeImpl ..> TrailAvailabilityService
TrailAvailabilityService ..> TrailInfo
TrailInfo --> Difficulty
```

Vue des interfaces réellement implémentées : TrailAvailabilityService appartient à application.services et TrailInfo à domain.hikes. Aucun agrégat Trail autonome ni adaptateur CCN réel n'est fourni dans cette version.

### 4.5 Notifications et rappels (`notifications`) — Priso

```mermaid
classDiagram
direction LR
class EmailService {
 <<interface>>
 send(to, subject, body)
}
class WeatherForecastService {
 <<interface>>
 forecastFor(trailName) String
}
class ReminderHistory {
 <<interface>>
 hasBeenSent(hikeId) Boolean
 markAsSent(hikeId)
}
class NotificationRetryQueue {
 <<interface>>
 enqueue(notification)
}
class PendingNotification {
 recipient: String
 subject: String
 body: String
}
class SendHikeReminderImpl
class CancelHikeImpl
SendHikeReminderImpl ..> EmailService
SendHikeReminderImpl ..> WeatherForecastService
SendHikeReminderImpl ..> ReminderHistory
CancelHikeImpl ..> EmailService
CancelHikeImpl ..> NotificationRetryQueue
NotificationRetryQueue ..> PendingNotification
```

Ces interfaces et données appartiennent à application.services. Les tests utilisent des stubs. La file conserve les notifications échouées, sans mécanisme de réexpédition fourni.

## 5. Réalisations de cas d'utilisation

Le **niveau 1** montre la collaboration entre l'implémentation de la commande (couche application) et les façades des sous-domaines. Le **niveau 2** montre, à l'intérieur des façades, l'utilisation des fabriques, des dépôts, des entités et de l'émetteur d'événements de domaine.

### 5.1 UC-01 — Parcourir les randonnées (Saad)

**Niveau 1**

```mermaid
sequenceDiagram
    actor V as Visiteur
    participant APP as :BrowseHikesImpl
    participant HF as :HikeFacade
    participant RF as :RegistrationFacade
    participant KF as :HikerFacade
    V->>APP: browseHikes(query)
    APP->>HF: findOpenHikes(criteria)
    HF-->>APP: hikes
    opt randonneur connecté
        APP->>KF: findHiker(hikerEmail)
        KF-->>APP: viewer
    end
    loop pour chaque randonnée
        APP->>KF: findHiker(organizerId)
        KF-->>APP: organisateur
        APP->>RF: confirmedCount(hikeId)
        RF-->>APP: n
    end
    APP-->>V: List<HikeSummary> triée par date
```

**Niveau 2** — lecture seule : aucun événement émis.

```mermaid
sequenceDiagram
    participant HF as :HikeFacadeImpl
    participant HR as :HikeRepository
    participant HC as :HikeCatalog
    participant RF as :RegistrationFacadeImpl
    participant RR as :RegistrationRepository
    participant WS as :WaitlistService
    HF->>HR: findAll()
    HR-->>HF: hikes
    HF->>HC: openHikes(hikes, criteria)
    HC-->>HF: randonnées OUVERTE filtrées et triées
    RF->>RR: findByHike(hikeId)
    RR-->>RF: registrations
    RF->>WS: confirmedCount(registrations)
    WS-->>RF: n
```

### 5.2 UC-02 — Enregistrer un randonneur (Saad)

**Niveau 1**

```mermaid
sequenceDiagram
    actor V as Visiteur membre
    participant APP as :RegisterHikerImpl
    participant IC as :InvitationCodeService
    participant PE as :PasswordEncoder
    participant KF as :HikerFacade
    V->>APP: registerHiker(query)
    APP->>IC: isValid(invitationCode)
    IC-->>APP: true
    APP->>PE: encode(password)
    PE-->>APP: passwordHash
    APP->>KF: registerHiker(email, ..., passwordHash, waiverAccepted, guardianName)
    KF-->>APP: hikerId
    APP-->>V: hikerId
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant KF as :HikerFacadeImpl
    participant KR as :HikerRepository
    participant FA as :HikerFactory
    participant H as hiker:Hiker
    participant EM as :DomainEventEmitter
    KF->>KR: existsById(email)
    KR-->>KF: false
    Note over KF: décharge acceptée, tuteur obligatoire si mineur
    KF->>FA: createHiker(NewHikerData)
    FA->>H: «create» (adhésion ACTIVE)
    FA-->>KF: hiker
    KF->>KR: save(hiker)
    KF->>EM: emit(HikerRegistered)
```

### 5.3 UC-05 — S'inscrire à une randonnée (Saad)

**Niveau 1**

```mermaid
sequenceDiagram
    actor R as Randonneur
    participant APP as :SignUpForHikeImpl
    participant KF as :HikerFacade
    participant HF as :HikeFacade
    participant RF as :RegistrationFacade
    participant ES as :EmailService
    R->>APP: signUpForHike(hikerEmail, hikeId)
    APP->>KF: getHiker(hikerEmail)
    KF-->>APP: hiker (adhésion active ?)
    APP->>HF: checkAcceptsSignUps(hikeId)
    HF-->>APP: hike
    Note over APP: rang difficulté ≤ rang habileté (D6)
    APP->>RF: signUp(hikeId, hikerId, capacity)
    RF-->>APP: SignUpResult
    opt confirmée et capacité atteinte
        APP->>HF: markFull(hikeId)
    end
    alt confirmée
        APP->>ES: send(confirmation)
    else en attente
        APP->>ES: send(position en liste d'attente)
    end
    APP-->>R: "CONFIRMEE" ou "EN_ATTENTE:rang"
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant RF as :RegistrationFacadeImpl
    participant RR as :RegistrationRepository
    participant WS as :WaitlistService
    participant FA as :RegistrationFactory
    participant EM as :DomainEventEmitter
    participant HF as :HikeFacadeImpl
    participant HR as :HikeRepository
    participant H as hike:Hike
    RF->>RR: findActive(hikeId, hikerId)
    RR-->>RF: null (pas de doublon)
    RF->>RR: findByHike(hikeId)
    RR-->>RF: registrations
    RF->>WS: hasFreePlace(registrations, capacity)
    alt place libre
        RF->>FA: createConfirmed(hikeId, hikerId)
        FA-->>RF: registration
        RF->>RR: save(registration)
        RF->>EM: emit(HikerSignedUp)
    else complète
        RF->>WS: nextPosition(registrations)
        RF->>FA: createWaitlisted(hikeId, hikerId, position)
        FA-->>RF: registration
        RF->>RR: save(registration)
        RF->>EM: emit(HikerWaitlisted)
    end
    Note over HF: markFull(hikeId), si capacité atteinte
    HF->>HR: findById(hikeId)
    HR-->>HF: hike
    HF->>H: markFull(at, SYSTEME)
    HF->>HR: save(hike)
    HF->>EM: emit(HikeBecameFull)
```

### 5.4 UC-06 — Annuler une inscription (Saad)

**Niveau 1**

```mermaid
sequenceDiagram
    actor R as Randonneur
    participant APP as :CancelSignUpImpl
    participant HF as :HikeFacade
    participant RF as :RegistrationFacade
    participant ES as :EmailService
    R->>APP: cancelSignUp(hikerEmail, hikeId)
    APP->>HF: checkBeforeDeadline(hikeId)
    HF-->>APP: hike
    APP->>RF: cancel(hikeId, hikerEmail)
    RF-->>APP: CancellationResult
    opt un randonneur a été promu
        APP->>ES: send(promotedHikerId, "Place confirmée")
    end
    opt place libérée sans promotion et randonnée complète
        APP->>HF: reopen(hikeId)
    end
    APP-->>R: annulation confirmée
```

**Niveau 2**

```mermaid
sequenceDiagram
    participant RF as :RegistrationFacadeImpl
    participant RR as :RegistrationRepository
    participant REG as reg:Registration
    participant WS as :WaitlistService
    participant NXT as next:Registration
    participant EM as :DomainEventEmitter
    RF->>RR: findActive(hikeId, hikerId)
    RR-->>RF: reg
    RF->>REG: cancel(at)
    RF->>RR: save(reg)
    RF->>EM: emit(RegistrationCancelled)
    RF->>RR: findByHike(hikeId)
    RR-->>RF: registrations
    RF->>WS: firstInLine(registrations)
    WS-->>RF: next
    opt l'inscription annulée était confirmée et next existe
        RF->>NXT: promote()
        RF->>RR: save(next)
        RF->>EM: emit(WaitlistedHikerPromoted)
        Note over RF: les autres en attente avancent d'un rang (D8)
    end
```

Si aucune promotion n'a lieu et que la randonnée était complète, `HikeFacade.reopen` rouvre la randonnée (`hike.reopen`, sauvegarde, événement `HikeReopened`), selon le même schéma que `markFull` en 5.3.

### 5.5 UC-07 — Mettre à jour un randonneur (Priso)

**Niveau 1**

```mermaid
sequenceDiagram
actor U as Randonneur ou administrateur
participant A as :UpdateHikerImpl
participant C as :CurrentUserProvider
participant F as :HikerFacade
U->>A: updateHiker(query)
A->>C: currentActor()
C-->>A: actor
alt accès non autorisé
 A-->>U: DomainRuleViolation
else accès autorisé
 Note over A: valider et convertir les données
 A->>F: updateHiker(hikerId, coordonnées, statut, certificat)
 F-->>A: retour
 A-->>U: succès
end
```

**Niveau 2**

```mermaid
sequenceDiagram
participant A as :UpdateHikerImpl
participant F as :HikerFacadeImpl
participant R as :HikerRepository
participant H as hiker:Hiker
participant E as :DomainEventEmitter
A->>F: updateHiker(...)
F->>R: findById(hikerId)
R-->>F: hiker
Note over F: valider les coordonnées et détecter les changements
opt au moins un changement
 opt coordonnées modifiées
  F->>H: updateContactInfo(...)
 end
 opt adhésion modifiée
  F->>H: updateMembershipStatus(status)
 end
 opt certificat modifié
  F->>H: approveOrganizer(certificate)
 end
 F->>R: save(hiker)
 opt coordonnées modifiées
  F->>E: emit(HikerContactUpdated)
 end
 opt adhésion modifiée
  F->>E: emit(HikerMembershipUpdated)
 end
 opt certificat modifié
  F->>E: emit(OrganizerApproved)
 end
end
F-->>A: retour
```

Les autorisations sont contrôlées dans la couche application. La façade assure les modifications et émet les événements après sauvegarde. Les quatre scénarios vérifient notamment les trois types d’événements et le refus d’une modification non autorisée de l’adhésion.

### 5.6 UC-08 — Fermer une randonnée (Priso)

**Niveau 1**

```mermaid
sequenceDiagram
actor S as Système
participant A as :CloseHikeImpl
participant F as :HikeFacade
S->>A: closeHike(query)
A->>F: getHike(hikeId)
F-->>A: hike
alt annulée, fermée ou échéance non atteinte
 A-->>S: aucune modification
else échéance atteinte
 A->>F: closeHike(hikeId)
 A-->>S: fermeture effectuée
end
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as :HikeFacadeImpl
participant R as :HikeRepository
participant H as hike:Hike
participant E as :DomainEventEmitter
F->>R: findById(hikeId)
R-->>F: hike
F->>H: close(clock.instant(), SYSTEME)
F->>R: save(hike)
F->>E: emit(HikeClosed)
```

La transition est conservée dans l’historique. La date de traitement provient de la commande.

### 5.7 UC-09 — Envoyer un rappel (Priso)

**Niveau 1**

```mermaid
sequenceDiagram
actor S as Système
participant A as :SendHikeReminderImpl
participant F as :HikeFacade
participant M as :ReminderHistory
participant W as :WeatherForecastService
participant R as :RegistrationFacade
participant K as :HikerFacade
participant E as :EmailService
S->>A: sendHikeReminder(query)
A->>F: getHike(hikeId)
F-->>A: hike
opt randonnée non annulée
 A->>M: hasBeenSent(hikeId)
 M-->>A: déjà envoyé ?
 opt non envoyé et départ demain
  A->>W: forecastFor(trailName)
  alt météo disponible
   W-->>A: prévisions
  else indisponible
   W-->>A: exception
   Note over A: texte de remplacement
  end
  A->>R: activeHikerIds(hikeId)
  R-->>A: participants
  loop chaque participant
   A->>K: getHiker(hikerId)
   K-->>A: hiker
   A->>E: send(hiker.id, subject, body)
  end
  A->>M: markAsSent(hikeId)
 end
end
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as :HikeFacadeImpl
participant HR as :HikeRepository
participant R as :RegistrationFacadeImpl
participant RR as :RegistrationRepository
participant K as :HikerFacadeImpl
participant KR as :HikerRepository
F->>HR: findById(hikeId)
HR-->>F: hike
R->>RR: findByHike(hikeId)
RR-->>R: registrations
Note over R: filtrer isActive et extraire hikerId
loop chaque participant
 K->>KR: findById(hikerId)
 KR-->>K: hiker
end
```

Lecture seule des agrégats. L’historique est marqué après les envois. Un échec de courriel interrompt le traitement ; un nouvel essai peut répéter des envois partiels. Une randonnée FERMEE reste admissible au rappel ; le scénario supplémentaire valide ce comportement.

### 5.8 UC-10 — Créer une randonnée (Priso)

**Niveau 1**

```mermaid
sequenceDiagram
actor O as Organisateur
participant A as :CreateHikeImpl
participant C as :CurrentUserProvider
participant K as :HikerFacade
participant T as :TrailAvailabilityService
participant F as :HikeFacade
O->>A: createHike(query)
A->>C: currentActor()
C-->>A: actor
Note over A: vérifier identité
A->>K: getHiker(organizerEmail)
K-->>A: organizer
Note over A: dates et certificat valide au départ
A->>T: findTrail(trailId)
T-->>A: trail
A->>T: isCcnAuthorized(trailId)
T-->>A: autorisé ?
A->>T: isOpen(trailId, date)
T-->>A: ouvert ?
Note over A: niveau, échéance, titre, description, durée et capacité
alt données valides
 A->>F: createHike(organizerId, title, description, trail, start, durationMinutes, deadline, capacity)
 F-->>A: hikeId
 A-->>O: hikeId
else règle violée
 A-->>O: DomainRuleViolation
end
```

**Niveau 2**

```mermaid
sequenceDiagram
participant K as :HikerFacadeImpl
participant KR as :HikerRepository
participant F as :HikeFacadeImpl
participant FA as :HikeFactory
participant R as :HikeRepository
participant E as :DomainEventEmitter
K->>KR: findById(organizerEmail)
KR-->>K: organizer
Note over F: construire HikeSchedule et Capacity
F->>FA: createHike(organizerId, title, description, trail, schedule, capacity)
FA-->>F: hike
F->>R: save(hike)
F->>E: emit(HikeCreated)
```

Le sentier est copié sous forme de TrailInfo. La fabrique fournit la randonnée et son identifiant ; le scénario valide vérifie sa présence et le statut OUVERTE.

### 5.9 UC-11 — Annuler une randonnée (Priso)

**Niveau 1**

```mermaid
sequenceDiagram
actor O as Organisateur
participant A as :CancelHikeImpl
participant F as :HikeFacade
participant R as :RegistrationFacade
participant E as :EmailService
participant Q as :NotificationRetryQueue
O->>A: cancelHike(query)
Note over A: motif obligatoire
A->>F: getHike(hikeId)
F-->>A: hike
Note over A: vérifier organizerId contre organizerEmail
A->>F: cancelHike(hikeId, organizerEmail)
F-->>A: annulation enregistrée
A->>R: activeHikerIds(hikeId)
R-->>A: participants
loop chaque participant
 A->>E: send(recipient, subject, body)
 alt échec du courriel
  E-->>A: exception
  A->>Q: enqueue(notification)
 else succès
  E-->>A: envoyé
 end
end
A-->>O: annulation effectuée
```

**Niveau 2**

```mermaid
sequenceDiagram
participant F as :HikeFacadeImpl
participant HR as :HikeRepository
participant H as hike:Hike
participant E as :DomainEventEmitter
participant R as :RegistrationFacadeImpl
participant RR as :RegistrationRepository
F->>HR: findById(hikeId)
HR-->>F: hike
F->>H: cancel(now(), clock.instant(), actorId)
alt randonnée déjà commencée ou règle violée
 H-->>F: DomainRuleViolation
else annulation autorisée
 F->>HR: save(hike)
 F->>E: emit(HikeCancelled)
 R->>RR: findByHike(hikeId)
 RR-->>R: registrations
 Note over R: filtrer isActive et extraire hikerId
end
```

L’annulation précède les notifications. Le motif est inclus dans le courriel, mais n’est pas transmis à la façade. L’identité est comparée au courriel de la commande, sans CurrentUserProvider dans cette implémentation.

Se connecter (UC-03), Se déconnecter (UC-04) et Générer le rapport d'utilisation des sentiers (UC-12) n'ont pas de réalisation, comme le demande l'énoncé.

## 6. Code et exécution des contrats

| Élément | Emplacement |
|---|---|
| Domaine | `src/main/kotlin/ca/cairn/carhms/domain/<sous-domaine>/` (entités, objets-valeurs, événements, fabriques, dépôts, services, façades) |
| Événements communs | `domain/common` (`DomainEvent`, `DomainEventEmitter`, `DomainRuleViolation`) |
| Implémentations des commandes | `application/usecases/implementation/` |
| Services extérieurs | `application/services/` (`EmailService`, `InvitationCodeService`, `PasswordEncoder`, `CurrentUserProvider`, `TrailAvailabilityService`, `WeatherForecastService`, `ReminderHistory`, `NotificationRetryQueue`) |
| Stubs | `src/test/kotlin/ca/cairn/carhms/stubs/` (fabriques, dépôts en mémoire, émetteur d'événements, services, horloge) |
| Définitions d'étapes | `src/test/kotlin/ca/cairn/carhms/contracts/` |
| Contrats | `src/test/resources/contracts/*.feature` |

Exécution (JDK 17 ou plus récent, idéalement JDK 21) :

```bash
./gradlew test                                  # tous les contrats
./gradlew test -Dcucumber.filter.tags=@saad     # contrats UC-01, UC-02, UC-05, UC-06 seulement
```

Tests de Priso :

```bash
./gradlew test -Dcucumber.filter.tags="@uc07 or @uc08 or @uc09 or @uc10 or @uc11"
./gradlew clean test
```

Résultat observé : 25 scénarios réussis, dont 16 pour UC-07 à UC-11, aucun échec ni scénario ignoré, et aucun avertissement de compilation lors de la dernière exécution de `./gradlew clean test`. Les services externes sont simulés. Les diagrammes décrivent la version actuelle et les écarts signalés restent à traiter selon les exigences du livrable.

## 7. Déclaration d'utilisation de l'IA générative

L'équipe a utilisé un assistant d'IA générative (Claude, Anthropic) pour proposer une première version du code du domaine des sous-domaines `hikes` et `registrations`, des définitions d'étapes, des stubs et des diagrammes Mermaid, à partir de notre livrable 1. L'équipe a vérifié chaque proposition par rapport aux contrats et aux exigences, l'a corrigée au besoin, et a exécuté les contrats avant la remise. Les décisions de conception de la section 3 ont été validées par l'équipe.

Priso a également utilisé ChatGPT (OpenAI) pour proposer et corriger les implémentations UC-07 à UC-11, les stubs, les étapes Cucumber et la documentation Mermaid. Les contrats ont été exécutés avec succès sur le poste de développement. Les diagrammes et les choix architecturaux restent à relire par l’équipe avant remise.

## 8. Références

- Kalala, K. (2026). *CAR-Req-01 : Document des exigences initiales du CAR-HMS*. Université d'Ottawa.
- Kalala, K. (2026). *SEG 3502 — Livrable 2 : Domaine* (énoncé).
- Équipe 9 (2026). *CAR-HMS — Livrable 1 : Analyse initiale du domaine*.
- SEG3102-Fall2026. *auction-system-tutorials*, branche `uc_realization`. GitHub.
- Evans, E. (2003). *Domain-Driven Design: Tackling Complexity in the Heart of Software*. Addison-Wesley.
- Cucumber. *Cucumber JVM documentation*. https://cucumber.io/docs/cucumber/
- Mermaid. *Class diagrams* et *Sequence diagrams*. https://mermaid.js.org/
