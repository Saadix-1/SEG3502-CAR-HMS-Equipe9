package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.services.CurrentUserProvider
import ca.cairn.carhms.application.services.UserRole
import ca.cairn.carhms.application.usecases.GetHikerProfile
import ca.cairn.carhms.application.usecases.HikerProfile
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikers.HikerFacade

class GetHikerProfileImpl(
    private val hikers: HikerFacade,
    private val currentUserProvider: CurrentUserProvider
) : GetHikerProfile {

    override fun getProfile(hikerEmail: String): HikerProfile {
        val actor = currentUserProvider.currentActor()

        if (actor.id != hikerEmail && actor.role != UserRole.ADMIN) {
            throw DomainRuleViolation("Accès au profil non autorisé")
        }

        val hiker = hikers.getHiker(hikerEmail)
        val certificate = hiker.organizerCertificate

        return HikerProfile(
            email = hiker.id,
            fullName = hiker.fullName,
            phone = hiker.phone,
            address = hiker.address,
            emergencyContactName = hiker.emergencyContact.name,
            emergencyContactPhone = hiker.emergencyContact.phone,
            skillLevel = hiker.skillLevel.label,
            membershipStatus = hiker.membershipStatus.name,
            certificateNumber = certificate?.number,
            certificateIssueDate = certificate?.issueDate?.toString(),
            certificateExpiryDate = certificate?.expiryDate?.toString(),
            organizerLevel = hiker.organizerLevel
        )
    }
}
