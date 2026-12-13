package ca.cairn.carhms.domain.registrations

import ca.cairn.carhms.domain.common.DomainEventEmitter
import ca.cairn.carhms.domain.common.DomainRuleViolation
import java.time.Clock

/** Résultat d'une inscription : statut, rang éventuel et capacité atteinte ou non. */
data class SignUpResult(
    val registrationId: String,
    val status: RegistrationStatus,
    val waitlistPosition: Int?,
    val capacityReached: Boolean
)

/** Résultat d'une annulation : randonneur promu éventuel et place libérée sans promotion. */
data class CancellationResult(
    val registrationId: String,
    val promotedHikerId: String?,
    val placeFreed: Boolean
)

/** Façade du sous-domaine Gestion des inscriptions. */
interface RegistrationFacade {
    fun signUp(hikeId: String, hikerId: String, capacity: Int): SignUpResult
    fun cancel(hikeId: String, hikerId: String): CancellationResult
    fun confirmedCount(hikeId: String): Int
    fun activeHikerIds(hikeId: String): List<String>

    /** Inscriptions actives d'un randonneur (vue « Mes inscriptions », livrable 3). */
    fun activeRegistrationsOf(hikerId: String): List<Registration>
}

class RegistrationFacadeImpl(
    private val factory: RegistrationFactory,
    private val repository: RegistrationRepository,
    private val emitter: DomainEventEmitter,
    private val clock: Clock,
    private val waitlistService: WaitlistService = WaitlistService()
) : RegistrationFacade {

    override fun signUp(hikeId: String, hikerId: String, capacity: Int): SignUpResult {
        if (repository.findActive(hikeId, hikerId) != null) {
            throw DomainRuleViolation("Le randonneur est déjà inscrit à cette randonnée")
        }
        val existing = repository.findByHike(hikeId)
        return if (waitlistService.hasFreePlace(existing, capacity)) {
            val registration = factory.createConfirmed(hikeId, hikerId)
            repository.save(registration)
            emitter.emit(HikerSignedUp(registration.id, hikeId, hikerId, clock.instant()))
            val reached = waitlistService.confirmedCount(existing) + 1 >= capacity
            SignUpResult(registration.id, RegistrationStatus.CONFIRMEE, null, reached)
        } else {
            val position = waitlistService.nextPosition(existing)
            val registration = factory.createWaitlisted(hikeId, hikerId, position)
            repository.save(registration)
            emitter.emit(HikerWaitlisted(registration.id, hikeId, hikerId, position.rank, clock.instant()))
            SignUpResult(registration.id, RegistrationStatus.EN_ATTENTE, position.rank, true)
        }
    }

    override fun cancel(hikeId: String, hikerId: String): CancellationResult {
        val registration = repository.findActive(hikeId, hikerId)
            ?: throw DomainRuleViolation("Aucune inscription active pour ce randonneur")
        val wasConfirmed = registration.status == RegistrationStatus.CONFIRMEE
        val cancelledRank = registration.waitlistPosition?.rank

        registration.cancel(clock.instant())
        repository.save(registration)
        emitter.emit(RegistrationCancelled(registration.id, hikeId, hikerId, clock.instant()))

        val remaining = repository.findByHike(hikeId)
        if (!wasConfirmed) {
            // Un randonneur en attente se retire : les suivants avancent d'un rang.
            waitlistService.waitlist(remaining)
                .filter { it.waitlistPosition!!.rank > cancelledRank!! }
                .forEach { it.moveUpInWaitlist(); repository.save(it) }
            return CancellationResult(registration.id, null, false)
        }

        val first = waitlistService.firstInLine(remaining)
            ?: return CancellationResult(registration.id, null, true)

        first.promote()
        repository.save(first)
        emitter.emit(WaitlistedHikerPromoted(first.id, hikeId, first.hikerId, clock.instant()))
        waitlistService.waitlist(repository.findByHike(hikeId)).forEach { it.moveUpInWaitlist(); repository.save(it) }
        return CancellationResult(registration.id, first.hikerId, false)
    }

    override fun confirmedCount(hikeId: String): Int = waitlistService.confirmedCount(repository.findByHike(hikeId))

    override fun activeHikerIds(hikeId: String): List<String> =
        repository.findByHike(hikeId).filter { it.isActive }.map { it.hikerId }

    override fun activeRegistrationsOf(hikerId: String): List<Registration> =
        repository.findByHiker(hikerId).filter { it.isActive }
}
