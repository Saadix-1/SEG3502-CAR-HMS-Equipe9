package ca.cairn.carhms.infrastructure.persistence.hikers

import ca.cairn.carhms.domain.hikers.EmergencyContact
import ca.cairn.carhms.domain.hikers.Hiker
import ca.cairn.carhms.domain.hikers.HikerFactory
import ca.cairn.carhms.domain.hikers.HikerRepository
import ca.cairn.carhms.domain.hikers.MembershipStatus
import ca.cairn.carhms.domain.hikers.NewHikerData
import ca.cairn.carhms.domain.hikers.OrganizerCertificate
import ca.cairn.carhms.domain.hikers.SkillLevel
import ca.cairn.carhms.domain.hikers.Waiver
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component
import org.springframework.stereotype.Repository
import java.time.Instant
import java.time.LocalDate

/**
 * Représentation persistante d'un randonneur et de son compte.
 * Le drapeau « admin » est une donnée de sécurité de l'infrastructure : il n'existe pas dans le domaine.
 */
@Entity
@Table(name = "hikers")
class HikerJpaEntity(
    @Id
    var email: String = "",
    var fullName: String = "",
    var phone: String = "",
    var address: String = "",
    var birthDate: LocalDate = LocalDate.of(2000, 1, 1),
    var emergencyContactName: String = "",
    var emergencyContactPhone: String = "",
    @Enumerated(EnumType.STRING)
    var skillLevel: SkillLevel = SkillLevel.DEBUTANT,
    var passwordHash: String = "",
    var waiverAcceptedAt: Instant = Instant.EPOCH,
    var guardianName: String? = null,
    @Enumerated(EnumType.STRING)
    var membershipStatus: MembershipStatus = MembershipStatus.ACTIVE,
    var certificateNumber: String? = null,
    var certificateIssueDate: LocalDate? = null,
    var certificateExpiryDate: LocalDate? = null,
    var organizerLevel: String? = null,
    @Column(name = "club_admin")
    var admin: Boolean = false
)

@Repository
interface SpringDataHikerRepository : JpaRepository<HikerJpaEntity, String>

/** Adaptateur : dépôt des randonneurs avec JPA. */
@Component
class JpaHikerRepository(private val jpa: SpringDataHikerRepository) : HikerRepository {

    override fun save(hiker: Hiker) {
        val entity = jpa.findById(hiker.id).orElseGet { HikerJpaEntity(email = hiker.id) }
        entity.fullName = hiker.fullName
        entity.phone = hiker.phone
        entity.address = hiker.address
        entity.birthDate = hiker.birthDate
        entity.emergencyContactName = hiker.emergencyContact.name
        entity.emergencyContactPhone = hiker.emergencyContact.phone
        entity.skillLevel = hiker.skillLevel
        entity.passwordHash = hiker.passwordHash
        entity.waiverAcceptedAt = hiker.waiver.acceptedAt
        entity.guardianName = hiker.waiver.guardianName
        entity.membershipStatus = hiker.membershipStatus
        val certificate = hiker.organizerCertificate
        entity.certificateNumber = certificate?.number
        entity.certificateIssueDate = certificate?.issueDate
        entity.certificateExpiryDate = certificate?.expiryDate
        entity.organizerLevel = certificate?.organizerLevel
        jpa.save(entity)
    }

    override fun findById(hikerId: String): Hiker? = jpa.findById(hikerId).map { it.toDomain() }.orElse(null)

    override fun existsById(hikerId: String): Boolean = jpa.existsById(hikerId)

    private fun HikerJpaEntity.toDomain(): Hiker {
        val hiker = Hiker(
            id = email,
            fullName = fullName,
            phone = phone,
            address = address,
            birthDate = birthDate,
            emergencyContact = EmergencyContact(emergencyContactName, emergencyContactPhone),
            skillLevel = skillLevel,
            passwordHash = passwordHash,
            waiver = Waiver(waiverAcceptedAt, guardianName),
            membershipStatus = membershipStatus
        )
        val number = certificateNumber
        val issued = certificateIssueDate
        val expires = certificateExpiryDate
        val level = organizerLevel
        if (number != null && issued != null && expires != null && level != null) {
            hiker.approveOrganizer(OrganizerCertificate(number, issued, expires, level))
        }
        return hiker
    }
}

/** Fabrique : le courriel sert d'identifiant (H4). */
@Component
class SimpleHikerFactory : HikerFactory {
    override fun createHiker(data: NewHikerData): Hiker = Hiker(
        data.email, data.fullName, data.phone, data.address, data.birthDate,
        data.emergencyContact, data.skillLevel, data.passwordHash, data.waiver
    )
}
