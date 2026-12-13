package ca.cairn.carhms.domain.hikes

import ca.cairn.carhms.domain.common.DomainRuleViolation
import java.time.Instant
import java.time.LocalDateTime

/**
 * Entité racine de l'agrégat Randonnée.
 * L'organisateur est référencé par id (sous-domaine hikers); le sentier par TrailInfo (copie de trails).
 */
class Hike(
    val id: String,
    val organizerId: String,
    val title: String,
    val description: String,
    val trail: TrailInfo,
    val schedule: HikeSchedule,
    val capacity: Capacity,
    createdAt: Instant
) {
    init {
        if (title.isBlank()) throw DomainRuleViolation("Le titre est obligatoire")
    }

    var status: HikeStatus = HikeStatus.OUVERTE
        private set

    private val transitions = mutableListOf(StatusTransition(null, HikeStatus.OUVERTE, createdAt, organizerId))

    /** Historique des transitions (agrégation UML : fait partie de l'agrégat). */
    val history: List<StatusTransition> get() = transitions.toList()

    val difficulty: Difficulty get() = trail.difficulty

    fun isBeforeDeadline(now: LocalDateTime): Boolean = !now.isAfter(schedule.registrationDeadline)

    fun hasStarted(now: LocalDateTime): Boolean = !now.isBefore(schedule.start)

    /** Une randonnée accepte des inscriptions si elle est ouverte ou complète (liste d'attente, H5) avant la date limite. */
    fun acceptsSignUps(now: LocalDateTime): Boolean =
        (status == HikeStatus.OUVERTE || status == HikeStatus.COMPLETE) && isBeforeDeadline(now)

    fun markFull(at: Instant, by: String) {
        if (status != HikeStatus.OUVERTE) throw DomainRuleViolation("Seule une randonnée ouverte peut devenir complète")
        changeStatus(HikeStatus.COMPLETE, at, by)
    }

    fun reopen(at: Instant, by: String) {
        if (status != HikeStatus.COMPLETE) throw DomainRuleViolation("Seule une randonnée complète peut être rouverte")
        changeStatus(HikeStatus.OUVERTE, at, by)
    }

    fun close(at: Instant, by: String) {
        if (status == HikeStatus.ANNULEE || status == HikeStatus.FERMEE) {
            throw DomainRuleViolation("La randonnée est déjà annulée ou fermée")
        }
        changeStatus(HikeStatus.FERMEE, at, by)
    }

    fun cancel(now: LocalDateTime, at: Instant, by: String) {
        if (status == HikeStatus.ANNULEE) throw DomainRuleViolation("La randonnée est déjà annulée")
        if (hasStarted(now)) throw DomainRuleViolation("Une randonnée commencée ne peut pas être annulée")
        changeStatus(HikeStatus.ANNULEE, at, by)
    }

    private fun changeStatus(to: HikeStatus, at: Instant, by: String) {
        transitions += StatusTransition(status, to, at, by)
        status = to
    }

    companion object {
        /**
         * Reconstitue une randonnée existante à partir de son état persistant (livrable 3).
         * Utilisé par les dépôts de l'infrastructure; le statut courant est le dernier de l'historique.
         */
        fun restore(
            id: String, organizerId: String, title: String, description: String,
            trail: TrailInfo, schedule: HikeSchedule, capacity: Capacity,
            history: List<StatusTransition>
        ): Hike {
            if (history.isEmpty()) throw DomainRuleViolation("Historique de statut manquant")
            val hike = Hike(id, organizerId, title, description, trail, schedule, capacity, history.first().at)
            hike.transitions.clear()
            hike.transitions.addAll(history)
            hike.status = history.last().to
            return hike
        }
    }
}
