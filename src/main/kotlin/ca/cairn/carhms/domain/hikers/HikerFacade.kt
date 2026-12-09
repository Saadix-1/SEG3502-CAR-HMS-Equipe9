package ca.cairn.carhms.domain.hikers

import ca.cairn.carhms.domain.common.DomainEventEmitter
import ca.cairn.carhms.domain.common.DomainRuleViolation
import java.time.Clock
import java.time.LocalDate

interface HikerFacade {

    fun registerHiker(
        email: String,
        fullName: String,
        phone: String,
        address: String,
        birthDate: LocalDate,
        emergencyContactName: String,
        emergencyContactPhone: String,
        skillLevel: String,
        passwordHash: String,
        waiverAccepted: Boolean,
        guardianName: String?
    ): String

    fun getHiker(hikerId: String): Hiker

    fun findHiker(hikerId: String): Hiker?

    fun updateHiker(
        hikerId: String,
        fullName: String?,
        phone: String?,
        address: String?,
        emergencyContact: EmergencyContact?,
        membershipStatus: MembershipStatus?,
        certificate: OrganizerCertificate?
    )
}

class HikerFacadeImpl(
    private val factory: HikerFactory,
    private val repository: HikerRepository,
    private val emitter: DomainEventEmitter,
    private val clock: Clock
) : HikerFacade {

    override fun registerHiker(
        email: String,
        fullName: String,
        phone: String,
        address: String,
        birthDate: LocalDate,
        emergencyContactName: String,
        emergencyContactPhone: String,
        skillLevel: String,
        passwordHash: String,
        waiverAccepted: Boolean,
        guardianName: String?
    ): String {

        if (repository.existsById(email)) {
            throw DomainRuleViolation("Courriel déjà utilisé")
        }

        if (!waiverAccepted) {
            throw DomainRuleViolation("La décharge doit être acceptée")
        }

        val today = LocalDate.now(clock)
        val isMinor = birthDate.plusYears(18).isAfter(today)

        if (isMinor && guardianName.isNullOrBlank()) {
            throw DomainRuleViolation(
                "Un mineur doit avoir l'accord de son tuteur légal"
            )
        }

        val hiker = factory.createHiker(
            NewHikerData(
                email,
                fullName,
                phone,
                address,
                birthDate,
                EmergencyContact(
                    emergencyContactName,
                    emergencyContactPhone
                ),
                SkillLevel.fromLabel(skillLevel),
                passwordHash,
                Waiver(
                    clock.instant(),
                    if (isMinor) guardianName else null
                )
            )
        )

        repository.save(hiker)

        emitter.emit(
            HikerRegistered(hiker.id, clock.instant())
        )

        return hiker.id
    }

    override fun getHiker(hikerId: String): Hiker =
        repository.findById(hikerId)
            ?: throw DomainRuleViolation(
                "Randonneur introuvable : $hikerId"
            )

    override fun findHiker(hikerId: String): Hiker? =
        repository.findById(hikerId)

    override fun updateHiker(
        hikerId: String,
        fullName: String?,
        phone: String?,
        address: String?,
        emergencyContact: EmergencyContact?,
        membershipStatus: MembershipStatus?,
        certificate: OrganizerCertificate?
    ) {

        val hiker = getHiker(hikerId)

        // Valider toutes les coordonnées avant toute modification.
        if (fullName != null && fullName.isBlank()) {
            throw DomainRuleViolation("Nom invalide")
        }

        if (phone != null && phone.isBlank()) {
            throw DomainRuleViolation("Téléphone invalide")
        }

        if (address != null && address.isBlank()) {
            throw DomainRuleViolation("Adresse invalide")
        }

        val contactChanged =
            (fullName != null && fullName != hiker.fullName) ||
            (phone != null && phone != hiker.phone) ||
            (address != null && address != hiker.address) ||
            (emergencyContact != null &&
                emergencyContact != hiker.emergencyContact)

        val membershipChanged =
            membershipStatus != null &&
                membershipStatus != hiker.membershipStatus

        val certificateChanged =
            certificate != null &&
                certificate != hiker.organizerCertificate

        if (!contactChanged &&
            !membershipChanged &&
            !certificateChanged
        ) {
            return
        }

        if (contactChanged) {
            hiker.updateContactInfo(
                fullName,
                phone,
                address,
                emergencyContact
            )
        }

        if (membershipChanged) {
            hiker.updateMembershipStatus(membershipStatus)
        }

        if (certificateChanged) {
            hiker.approveOrganizer(certificate)
        }

        repository.save(hiker)

        if (contactChanged) {
            emitter.emit(
                HikerContactUpdated(
                    hiker.id,
                    clock.instant()
                )
            )
        }

        if (membershipChanged) {
            emitter.emit(
                HikerMembershipUpdated(
                    hiker.id,
                    membershipStatus,
                    clock.instant()
                )
            )
        }

        if (certificateChanged) {
            emitter.emit(
                OrganizerApproved(
                    hiker.id,
                    certificate.number,
                    clock.instant()
                )
            )
        }
    }
}
