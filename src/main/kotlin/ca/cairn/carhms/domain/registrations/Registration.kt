package ca.cairn.carhms.domain.registrations

import ca.cairn.carhms.domain.common.DomainRuleViolation
import java.time.Instant

enum class RegistrationStatus { CONFIRMEE, EN_ATTENTE, ANNULEE }

/** Objet-valeur : rang dans la liste d'attente (1 = premier). */
data class WaitlistPosition(val rank: Int) {
    init {
        if (rank < 1) throw DomainRuleViolation("Rang de liste d'attente invalide")
    }
}

/**
 * Entité racine de l'agrégat Inscription.
 * La randonnée et le randonneur sont d'autres agrégats : référencés par id.
 */
class Registration(
    val id: String,
    val hikeId: String,
    val hikerId: String,
    status: RegistrationStatus,
    waitlistPosition: WaitlistPosition?,
    val registeredAt: Instant
) {
    init {
        if (status == RegistrationStatus.EN_ATTENTE && waitlistPosition == null) {
            throw DomainRuleViolation("Une inscription en attente doit avoir un rang")
        }
    }

    var status: RegistrationStatus = status
        private set

    var waitlistPosition: WaitlistPosition? = waitlistPosition
        private set

    var cancelledAt: Instant? = null
        private set

    val isActive: Boolean get() = status != RegistrationStatus.ANNULEE

    fun cancel(at: Instant) {
        if (status == RegistrationStatus.ANNULEE) throw DomainRuleViolation("L'inscription est déjà annulée")
        status = RegistrationStatus.ANNULEE
        waitlistPosition = null
        cancelledAt = at
    }

    fun promote() {
        if (status != RegistrationStatus.EN_ATTENTE) throw DomainRuleViolation("Seule une inscription en attente peut être promue")
        status = RegistrationStatus.CONFIRMEE
        waitlistPosition = null
    }

    fun moveUpInWaitlist() {
        val current = waitlistPosition ?: return
        if (current.rank > 1) waitlistPosition = WaitlistPosition(current.rank - 1)
    }

    companion object {
        /** Reconstitue une inscription existante à partir de son état persistant (livrable 3). */
        fun restore(
            id: String, hikeId: String, hikerId: String, status: RegistrationStatus,
            waitlistPosition: WaitlistPosition?, registeredAt: Instant, cancelledAt: Instant?
        ): Registration {
            val registration = Registration(id, hikeId, hikerId, status, waitlistPosition, registeredAt)
            registration.cancelledAt = cancelledAt
            return registration
        }
    }
}
