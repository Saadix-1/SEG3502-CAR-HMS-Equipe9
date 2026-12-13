package ca.cairn.carhms.infrastructure.persistence.registrations

import ca.cairn.carhms.domain.registrations.Registration
import ca.cairn.carhms.domain.registrations.RegistrationFactory
import ca.cairn.carhms.domain.registrations.RegistrationRepository
import ca.cairn.carhms.domain.registrations.RegistrationStatus
import ca.cairn.carhms.domain.registrations.WaitlistPosition
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component
import org.springframework.stereotype.Repository
import java.time.Clock
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "registrations")
class RegistrationJpaEntity(
    @Id
    var id: String = "",
    var hikeId: String = "",
    var hikerId: String = "",
    @Enumerated(EnumType.STRING)
    var status: RegistrationStatus = RegistrationStatus.CONFIRMEE,
    var waitlistRank: Int? = null,
    var registeredAt: Instant = Instant.EPOCH,
    var cancelledAt: Instant? = null
)

@Repository
interface SpringDataRegistrationRepository : JpaRepository<RegistrationJpaEntity, String> {
    fun findByHikeId(hikeId: String): List<RegistrationJpaEntity>
    fun findByHikerId(hikerId: String): List<RegistrationJpaEntity>
    fun findFirstByHikeIdAndHikerIdAndStatusNot(hikeId: String, hikerId: String, status: RegistrationStatus): RegistrationJpaEntity?
}

/** Adaptateur : dépôt des inscriptions avec JPA. */
@Component
class JpaRegistrationRepository(private val jpa: SpringDataRegistrationRepository) : RegistrationRepository {

    override fun save(registration: Registration) {
        jpa.save(
            RegistrationJpaEntity(
                id = registration.id,
                hikeId = registration.hikeId,
                hikerId = registration.hikerId,
                status = registration.status,
                waitlistRank = registration.waitlistPosition?.rank,
                registeredAt = registration.registeredAt,
                cancelledAt = registration.cancelledAt
            )
        )
    }

    override fun findById(registrationId: String): Registration? =
        jpa.findById(registrationId).map { it.toDomain() }.orElse(null)

    override fun findByHike(hikeId: String): List<Registration> = jpa.findByHikeId(hikeId).map { it.toDomain() }

    override fun findActive(hikeId: String, hikerId: String): Registration? =
        jpa.findFirstByHikeIdAndHikerIdAndStatusNot(hikeId, hikerId, RegistrationStatus.ANNULEE)?.toDomain()

    override fun findByHiker(hikerId: String): List<Registration> = jpa.findByHikerId(hikerId).map { it.toDomain() }

    private fun RegistrationJpaEntity.toDomain() = Registration.restore(
        id, hikeId, hikerId, status, waitlistRank?.let { WaitlistPosition(it) }, registeredAt, cancelledAt
    )
}

/** Fabrique : attribue un UUID et l'horodatage aux nouvelles inscriptions. */
@Component
class UuidRegistrationFactory(private val clock: Clock) : RegistrationFactory {
    override fun createConfirmed(hikeId: String, hikerId: String): Registration =
        Registration(UUID.randomUUID().toString(), hikeId, hikerId, RegistrationStatus.CONFIRMEE, null, clock.instant())

    override fun createWaitlisted(hikeId: String, hikerId: String, position: WaitlistPosition): Registration =
        Registration(UUID.randomUUID().toString(), hikeId, hikerId, RegistrationStatus.EN_ATTENTE, position, clock.instant())
}
