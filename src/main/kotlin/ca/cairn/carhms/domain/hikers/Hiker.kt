
package ca.cairn.carhms.domain.hikers

import ca.cairn.carhms.domain.common.DomainRuleViolation
import java.time.Instant
import java.time.LocalDate
import java.time.Period

enum class SkillLevel(val label: String, val rank: Int) {
    DEBUTANT("débutant", 1),
    INTERMEDIAIRE("intermédiaire", 2),
    AVANCE("avancé", 3),
    EXPERT("expert", 4);

    companion object {
        fun fromLabel(label: String): SkillLevel =
            entries.firstOrNull {
                it.label.equals(label.trim(), ignoreCase = true) ||
                it.name.equals(label.trim(), ignoreCase = true)
            } ?: throw DomainRuleViolation("Niveau d'habileté inconnu : $label")
    }
}

enum class MembershipStatus { ACTIVE, INACTIVE }

data class EmergencyContact(val name: String, val phone: String) {
    init {
        if (name.isBlank() || phone.isBlank()) {
            throw DomainRuleViolation("Personne-ressource incomplète")
        }
    }
}

data class Waiver(val acceptedAt: Instant, val guardianName: String?)

/** Certificat autorisant un randonneur à organiser des randonnées. */
data class OrganizerCertificate(
    val number: String,
    val issueDate: LocalDate,
    val expiryDate: LocalDate,
    val organizerLevel: String
) {
    init {
        if (number.isBlank()) throw DomainRuleViolation("Numéro de certificat invalide")
        if (expiryDate.isBefore(issueDate)) {
            throw DomainRuleViolation("La date d'expiration précède la date d'émission")
        }
        if (organizerLevel.isBlank()) {
            throw DomainRuleViolation("Niveau d'organisateur obligatoire")
        }
    }

    fun isValidOn(date: LocalDate): Boolean =
        !date.isBefore(issueDate) && !date.isAfter(expiryDate)
}

class Hiker(
    val id: String,
    fullName: String,
    phone: String,
    address: String,
    val birthDate: LocalDate,
    emergencyContact: EmergencyContact,
    val skillLevel: SkillLevel,
    val passwordHash: String,
    val waiver: Waiver,
    membershipStatus: MembershipStatus = MembershipStatus.ACTIVE
) {
    init {
        if (!id.contains("@")) throw DomainRuleViolation("Courriel invalide")
        if (fullName.isBlank() || phone.isBlank() || address.isBlank()) {
            throw DomainRuleViolation("Champs obligatoires manquants")
        }
    }

    var fullName: String = fullName
        private set
    var phone: String = phone
        private set
    var address: String = address
        private set
    var emergencyContact: EmergencyContact = emergencyContact
        private set
    var membershipStatus: MembershipStatus = membershipStatus
        private set

    var organizerCertificate: OrganizerCertificate? = null
        private set

    val organizerLevel: String?
        get() = organizerCertificate?.organizerLevel

    val hasActiveMembership: Boolean
        get() = membershipStatus == MembershipStatus.ACTIVE

    fun isMinorOn(date: LocalDate): Boolean =
        Period.between(birthDate, date).years < 18

    fun updateContactInfo(
        fullName: String?,
        phone: String?,
        address: String?,
        emergencyContact: EmergencyContact?
    ) {
        fullName?.let {
            if (it.isBlank()) throw DomainRuleViolation("Nom invalide")
            this.fullName = it
        }
        phone?.let {
            if (it.isBlank()) throw DomainRuleViolation("Téléphone invalide")
            this.phone = it
        }
        address?.let {
            if (it.isBlank()) throw DomainRuleViolation("Adresse invalide")
            this.address = it
        }
        emergencyContact?.let { this.emergencyContact = it }
    }

    fun updateMembershipStatus(status: MembershipStatus) {
        membershipStatus = status
    }

    fun approveOrganizer(certificate: OrganizerCertificate) {
        organizerCertificate = certificate
    }
}
