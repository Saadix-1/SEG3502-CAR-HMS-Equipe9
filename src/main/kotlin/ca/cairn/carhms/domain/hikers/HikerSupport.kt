package ca.cairn.carhms.domain.hikers

import ca.cairn.carhms.domain.common.DomainEvent
import java.time.Instant
import java.time.LocalDate

data class HikerRegistered(val hikerId: String, override val occurredAt: Instant) : DomainEvent

/** Données d'inscription d'un randonneur, transmises par la couche application à la fabrique. */
data class NewHikerData(
    val email: String,
    val fullName: String,
    val phone: String,
    val address: String,
    val birthDate: LocalDate,
    val emergencyContact: EmergencyContact,
    val skillLevel: SkillLevel,
    val passwordHash: String,
    val waiver: Waiver
)

/** Fabrique de randonneurs. */
interface HikerFactory {
    fun createHiker(data: NewHikerData): Hiker
}

/** Dépôt des randonneurs. */
interface HikerRepository {
    fun save(hiker: Hiker)
    fun findById(hikerId: String): Hiker?
    fun existsById(hikerId: String): Boolean = findById(hikerId) != null
}

/** Modification des coordonnées d'un randonneur. */
data class HikerContactUpdated(
    val hikerId: String,
    override val occurredAt: Instant
) : DomainEvent

/** Modification du statut d'adhésion. */
data class HikerMembershipUpdated(
    val hikerId: String,
    val status: MembershipStatus,
    override val occurredAt: Instant
) : DomainEvent

/** Approbation d'un organisateur de randonnée. */
data class OrganizerApproved(
    val hikerId: String,
    val certificateNumber: String,
    override val occurredAt: Instant
) : DomainEvent
