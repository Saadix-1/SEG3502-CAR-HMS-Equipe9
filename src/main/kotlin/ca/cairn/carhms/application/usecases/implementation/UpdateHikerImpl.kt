package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.dtos.queries.UpdateHikerQuery
import ca.cairn.carhms.application.services.CurrentUserProvider
import ca.cairn.carhms.application.services.UserRole
import ca.cairn.carhms.application.usecases.UpdateHiker
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikers.EmergencyContact
import ca.cairn.carhms.domain.hikers.HikerFacade
import ca.cairn.carhms.domain.hikers.MembershipStatus
import ca.cairn.carhms.domain.hikers.OrganizerCertificate
import ca.cairn.carhms.domain.hikers.SkillLevel
import java.time.LocalDate
import java.time.format.DateTimeParseException

class UpdateHikerImpl(
    private val hikerFacade: HikerFacade,
    private val currentUserProvider: CurrentUserProvider
) : UpdateHiker {

    override fun updateHiker(query: UpdateHikerQuery) {

        val actor = currentUserProvider.currentActor()
        val isAdmin = actor.role == UserRole.ADMIN

        if (!isAdmin && actor.id != query.hikerEmail) {
            throw DomainRuleViolation(
                "Accès refusé : modification non autorisée"
            )
        }

        val changesMembership = query.membershipStatus != null

        val changesCertificate = listOf(
            query.certificateNumber,
            query.certificateIssueDate,
            query.certificateExpiryDate,
            query.organizerLevel
        ).any { it != null }

        if (!isAdmin &&
            (changesMembership || changesCertificate)
        ) {
            throw DomainRuleViolation(
                "Seul un administrateur peut modifier " +
                    "l'adhésion ou approuver un organisateur"
            )
        }

        val emergencyContact = when {

            query.emergencyContactName == null &&
                query.emergencyContactPhone == null -> null

            query.emergencyContactName.isNullOrBlank() ||
                query.emergencyContactPhone.isNullOrBlank() ->
                throw DomainRuleViolation(
                    "Les informations du contact d'urgence sont incomplètes"
                )

            else -> EmergencyContact(
                query.emergencyContactName,
                query.emergencyContactPhone
            )
        }

        val membershipStatus = query.membershipStatus?.let {
            MembershipStatus.entries.firstOrNull { status ->
                status.name.equals(it.trim(), ignoreCase = true)
            } ?: throw DomainRuleViolation(
                "Statut d'adhésion invalide : $it"
            )
        }

        val certificate = if (changesCertificate) {

            if (
                query.certificateNumber.isNullOrBlank() ||
                query.certificateIssueDate.isNullOrBlank() ||
                query.certificateExpiryDate.isNullOrBlank() ||
                query.organizerLevel.isNullOrBlank()
            ) {
                throw DomainRuleViolation(
                    "Les informations du certificat sont incomplètes"
                )
            }

            val level = SkillLevel.fromLabel(query.organizerLevel)

            try {
                OrganizerCertificate(
                    number = query.certificateNumber,
                    issueDate = LocalDate.parse(
                        query.certificateIssueDate
                    ),
                    expiryDate = LocalDate.parse(
                        query.certificateExpiryDate
                    ),
                    organizerLevel = level.label
                )
            } catch (e: DateTimeParseException) {
                throw DomainRuleViolation(
                    "Format de date du certificat invalide"
                )
            }

        } else {
            null
        }

        hikerFacade.updateHiker(
            hikerId = query.hikerEmail,
            fullName = query.fullName,
            phone = query.phone,
            address = query.address,
            emergencyContact = emergencyContact,
            membershipStatus = membershipStatus,
            certificate = certificate
        )
    }
}
