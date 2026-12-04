# CAR-HMS — Équipe 9

Système de gestion des événements de randonnée Cairn (SEG 3502, automne 2026).

- Livrable 1 : analyse initiale du domaine (contrats initiaux).
- **Livrable 2 : domaine** — voir [`docs/livrable2.md`](docs/livrable2.md).

## Structure

```
src/main/kotlin/ca/cairn/carhms/
  domain/common/            DomainEvent, DomainEventEmitter, DomainRuleViolation
  domain/hikes/             Randonnées : Hike, objets-valeurs, événements, HikeFactory, HikeRepository, HikeCatalog, HikeFacade
  domain/registrations/     Inscriptions : Registration, WaitlistService, RegistrationFactory, RegistrationRepository, RegistrationFacade
  domain/hikers/            Randonneurs : Hiker, HikerFactory, HikerRepository, HikerFacade
  domain/trails/            Sentiers
  domain/notifications/     Notifications et rappels
  application/usecases/     Interfaces des commandes (livrable 1)
  application/usecases/implementation/  Réalisations des cas d'utilisation
  application/services/     Services extérieurs (courriel, codes d'invitation, hachage)
src/test/kotlin/ca/cairn/carhms/
  stubs/                    Stubs des fabriques, dépôts, émetteur d'événements et services
  contracts/                Définitions d'étapes Cucumber + RunCucumberTest
src/test/resources/contracts/  Contrats Cucumber (Gherkin en français)
```

## Exécuter les contrats

Prérequis : JDK 17 ou plus récent (JDK 21 recommandé). Gradle est fourni par le wrapper.

```bash
./gradlew test                                  # tous les contrats
./gradlew test -Dcucumber.filter.tags=@saad     # UC-01, UC-02, UC-05, UC-06
```

Sur macOS, si la version de Java par défaut est trop récente pour Gradle :
`export JAVA_HOME=$(/usr/libexec/java_home -v 21)`.
