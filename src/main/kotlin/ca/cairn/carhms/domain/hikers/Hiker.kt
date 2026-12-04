package ca.cairn.carhms.domain.hikers

import ca.cairn.carhms.domain.common.DomainRuleViolation
import java.time.Instant
import java.time.LocalDate
import java.time.Period

/** Niveaux d'habileté des randonneurs, ordonnés par rang (correspondance avec Difficulty, H1). */
enum class SkillLevel(val label: String, val rank: Int) {
    DEBUTANT("débutant", 1),
    INTERMEDIAIRE("intermédiaire", 2),
    AVANCE("avancé", 3),
    EXPERT("expert", 4);

    companion object {
        fun fromLabel(label: String): SkillLevel =
            entries.firstOrNull { it.label.equals(label.trim(), ignoreCase = true) || it.name.equals(label.trim(), ignoreCase = true) }
                ?: throw DomainRuleViolation("Niveau d'habileté inconnu : $label")
    }
}

enum class MembershipStatus { ACTIVE, INACTIVE }

/** Objet-valeur : personne-ressource en cas d'urgence. */
data class EmergencyContact(val name: String, val phone: String) {
    init {
        if (name.isBlank() || phone.isBlank()) throw DomainRuleViolation("Personne-ressource incomplète")
    }
}

/** Objet-valeur : décharge acceptée (par le randonneur ou, s'il est mineur, par son tuteur légal). */
data class Waiver(val acceptedAt: Instant, val guardianName: String?)

/**
 * Entité racine de l'agrégat Randonneur, identifiée par son courriel (H4).
 * Base minimale requise par UC-02 et UC-05; complétée par le travail de Priso (UC-07, certificats, rôles).
 */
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
        if (fullName.isBlank() || phone.isBlank() || address.isBlank()) throw DomainRuleViolation("Champs obligatoires manquants")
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

    val hasActiveMembership: Boolean get() = membershipStatus == MembershipStatus.ACTIVE

    fun isMinorOn(date: LocalDate): Boolean = Period.between(birthDate, date).years < 18

    fun updateContactInfo(fullName: String?, phone: String?, address: String?, emergencyContact: EmergencyContact?) {
        fullName?.let { if (it.isBlank()) throw DomainRuleViolation("Nom invalide"); this.fullName = it }
        phone?.let { if (it.isBlank()) throw DomainRuleViolation("Téléphone invalide"); this.phone = it }
        address?.let { if (it.isBlank()) throw DomainRuleViolation("Adresse invalide"); this.address = it }
        emergencyContact?.let { this.emergencyContact = it }
    }
}
