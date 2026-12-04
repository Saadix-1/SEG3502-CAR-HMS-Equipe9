package ca.cairn.carhms.domain.common

import java.time.Instant

/** Événement de domaine : un fait survenu dans le domaine, émis à chaque changement d'état. */
interface DomainEvent {
    val occurredAt: Instant
}

/** Émetteur d'événements de domaine. L'implémentation réelle viendra au livrable 3 (stub en test). */
interface DomainEventEmitter {
    fun emit(event: DomainEvent)
}

/** Levée lorsqu'une règle métier empêche l'opération demandée. */
class DomainRuleViolation(message: String) : RuntimeException(message)

/** Identifiant de l'acteur « système » pour les transitions automatiques (voir bonus 3 du livrable 1). */
const val SYSTEM_ACTOR = "SYSTEME"
