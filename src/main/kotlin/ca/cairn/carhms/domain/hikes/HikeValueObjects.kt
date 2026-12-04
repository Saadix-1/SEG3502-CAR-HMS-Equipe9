package ca.cairn.carhms.domain.hikes

import ca.cairn.carhms.domain.common.DomainRuleViolation
import java.time.Instant
import java.time.LocalDateTime

/** Niveaux de difficulté des sentiers (échelle CCN), ordonnés par rang (hypothèse H1). */
enum class Difficulty(val label: String, val rank: Int) {
    FACILE("facile", 1),
    MODERE("modéré", 2),
    DIFFICILE("difficile", 3),
    TRES_DIFFICILE("très difficile", 4);

    companion object {
        fun fromLabel(label: String): Difficulty =
            entries.firstOrNull { it.label.equals(label.trim(), ignoreCase = true) || it.name.equals(label.trim(), ignoreCase = true) }
                ?: throw DomainRuleViolation("Difficulté inconnue : $label")
    }
}

/** Statuts du cycle de vie d'une randonnée. */
enum class HikeStatus { OUVERTE, COMPLETE, FERMEE, ANNULEE }

/** Objet-valeur : copie des informations du sentier au moment de la création (référence par id au sous-domaine trails). */
data class TrailInfo(val trailId: String, val trailName: String, val difficulty: Difficulty) {
    init {
        if (trailId.isBlank() || trailName.isBlank()) throw DomainRuleViolation("Sentier invalide")
    }
}

/** Objet-valeur : capacité maximale d'une randonnée. */
data class Capacity(val max: Int) {
    init {
        if (max <= 0) throw DomainRuleViolation("La capacité doit être positive")
    }
}

/** Objet-valeur : horaire d'une randonnée et date limite d'inscription. */
data class HikeSchedule(
    val start: LocalDateTime,
    val durationMinutes: Int,
    val registrationDeadline: LocalDateTime
) {
    init {
        if (durationMinutes <= 0) throw DomainRuleViolation("La durée doit être positive")
        if (registrationDeadline.isAfter(start)) throw DomainRuleViolation("La date limite doit précéder le départ")
        if (registrationDeadline.isBefore(start.minusDays(14))) {
            throw DomainRuleViolation("La date limite ne peut précéder le départ de plus de deux semaines")
        }
    }
}

/** Objet-valeur : transition de statut historisée (qui, quand, de quel statut vers quel statut). */
data class StatusTransition(
    val from: HikeStatus?,
    val to: HikeStatus,
    val at: Instant,
    val by: String
)
