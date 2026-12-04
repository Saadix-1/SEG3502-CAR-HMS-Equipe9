package ca.cairn.carhms.domain.registrations

/** Service de domaine : règles de capacité et de liste d'attente pour les inscriptions d'une randonnée. */
class WaitlistService {

    fun confirmedCount(registrations: List<Registration>): Int =
        registrations.count { it.status == RegistrationStatus.CONFIRMEE }

    fun hasFreePlace(registrations: List<Registration>, capacity: Int): Boolean =
        confirmedCount(registrations) < capacity

    fun waitlist(registrations: List<Registration>): List<Registration> =
        registrations.filter { it.status == RegistrationStatus.EN_ATTENTE }
            .sortedBy { it.waitlistPosition!!.rank }

    fun nextPosition(registrations: List<Registration>): WaitlistPosition =
        WaitlistPosition(waitlist(registrations).size + 1)

    fun firstInLine(registrations: List<Registration>): Registration? = waitlist(registrations).firstOrNull()
}
