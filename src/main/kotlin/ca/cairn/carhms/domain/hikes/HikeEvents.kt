package ca.cairn.carhms.domain.hikes

import ca.cairn.carhms.domain.common.DomainEvent
import java.time.Instant

data class HikeCreated(val hikeId: String, val organizerId: String, override val occurredAt: Instant) : DomainEvent

data class HikeBecameFull(val hikeId: String, override val occurredAt: Instant) : DomainEvent

data class HikeReopened(val hikeId: String, override val occurredAt: Instant) : DomainEvent

data class HikeClosed(val hikeId: String, val closedBy: String, override val occurredAt: Instant) : DomainEvent

data class HikeCancelled(val hikeId: String, val cancelledBy: String, override val occurredAt: Instant) : DomainEvent
