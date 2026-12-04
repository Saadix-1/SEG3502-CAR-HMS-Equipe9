package ca.cairn.carhms.domain.registrations

import ca.cairn.carhms.domain.common.DomainEvent
import java.time.Instant

data class HikerSignedUp(
    val registrationId: String, val hikeId: String, val hikerId: String,
    override val occurredAt: Instant
) : DomainEvent

data class HikerWaitlisted(
    val registrationId: String, val hikeId: String, val hikerId: String, val position: Int,
    override val occurredAt: Instant
) : DomainEvent

data class RegistrationCancelled(
    val registrationId: String, val hikeId: String, val hikerId: String,
    override val occurredAt: Instant
) : DomainEvent

data class WaitlistedHikerPromoted(
    val registrationId: String, val hikeId: String, val hikerId: String,
    override val occurredAt: Instant
) : DomainEvent
