package ca.cairn.carhms.domain.hikes

import ca.cairn.carhms.domain.common.DomainEventEmitter
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.common.SYSTEM_ACTOR
import java.time.Clock
import java.time.LocalDateTime

/** Façade du sous-domaine Gestion des randonnées : seul point d'entrée de la couche application. */
interface HikeFacade {
    fun createHike(
        organizerId: String,
        title: String,
        description: String,
        trail: TrailInfo,
        start: LocalDateTime,
        durationMinutes: Int,
        registrationDeadline: LocalDateTime,
        capacity: Int
    ): String

    fun findByOrganizer(organizerId: String): List<Hike>

    fun findAllHikes(): List<Hike>

    fun getHike(hikeId: String): Hike
    fun findOpenHikes(criteria: HikeCriteria): List<Hike>

    /** Vérifie qu'on peut s'inscrire (statut ouvert/complet, date limite non passée) et retourne la randonnée. */
    fun checkAcceptsSignUps(hikeId: String): Hike

    /** Vérifie que la date limite d'inscription n'est pas passée (annulation d'inscription, UC-06). */
    fun checkBeforeDeadline(hikeId: String): Hike

    fun markFull(hikeId: String)
    fun reopen(hikeId: String)
    fun closeHike(hikeId: String)
    fun cancelHike(hikeId: String, actorId: String)
}

class HikeFacadeImpl(
    private val factory: HikeFactory,
    private val repository: HikeRepository,
    private val emitter: DomainEventEmitter,
    private val clock: Clock,
    private val catalog: HikeCatalog = HikeCatalog()
) : HikeFacade {

    override fun createHike(
        organizerId: String,
        title: String,
        description: String,
        trail: TrailInfo,
        start: LocalDateTime,
        durationMinutes: Int,
        registrationDeadline: LocalDateTime,
        capacity: Int
    ): String {
        val hike = factory.createHike(
            organizerId, title, description, trail,
            HikeSchedule(start, durationMinutes, registrationDeadline),
            Capacity(capacity)
        )
        repository.save(hike)
        emitter.emit(HikeCreated(hike.id, organizerId, clock.instant()))
        return hike.id
    }

    override fun findByOrganizer(organizerId: String): List<Hike> =
        repository.findAll()
            .filter { it.organizerId.equals(organizerId, ignoreCase = true) }
            .sortedBy { it.schedule.start }

    override fun findAllHikes(): List<Hike> =
        repository.findAll()

    override fun getHike(hikeId: String): Hike =
        repository.findById(hikeId) ?: throw DomainRuleViolation("Randonnée introuvable : $hikeId")

    override fun findOpenHikes(criteria: HikeCriteria): List<Hike> =
        catalog.openHikes(repository.findAll(), criteria)

    override fun checkAcceptsSignUps(hikeId: String): Hike {
        val hike = getHike(hikeId)
        if (!hike.acceptsSignUps(now())) throw DomainRuleViolation("La randonnée n'accepte plus d'inscriptions")
        return hike
    }

    override fun checkBeforeDeadline(hikeId: String): Hike {
        val hike = getHike(hikeId)
        if (!hike.isBeforeDeadline(now())) throw DomainRuleViolation("La date limite d'inscription est passée")
        return hike
    }

    override fun markFull(hikeId: String) {
        val hike = getHike(hikeId)
        hike.markFull(clock.instant(), SYSTEM_ACTOR)
        repository.save(hike)
        emitter.emit(HikeBecameFull(hikeId, clock.instant()))
    }

    override fun reopen(hikeId: String) {
        val hike = getHike(hikeId)
        hike.reopen(clock.instant(), SYSTEM_ACTOR)
        repository.save(hike)
        emitter.emit(HikeReopened(hikeId, clock.instant()))
    }

    override fun closeHike(hikeId: String) {
        val hike = getHike(hikeId)
        hike.close(clock.instant(), SYSTEM_ACTOR)
        repository.save(hike)
        emitter.emit(HikeClosed(hikeId, SYSTEM_ACTOR, clock.instant()))
    }

    override fun cancelHike(hikeId: String, actorId: String) {
        val hike = getHike(hikeId)
        hike.cancel(now(), clock.instant(), actorId)
        repository.save(hike)
        emitter.emit(HikeCancelled(hikeId, actorId, clock.instant()))
    }

    private fun now(): LocalDateTime = LocalDateTime.now(clock)
}
