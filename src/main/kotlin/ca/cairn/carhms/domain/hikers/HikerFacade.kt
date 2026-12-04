package ca.cairn.carhms.domain.hikers

import ca.cairn.carhms.domain.common.DomainEventEmitter
import ca.cairn.carhms.domain.common.DomainRuleViolation
import java.time.Clock
import java.time.LocalDate

/**
 * Façade du sous-domaine Gestion des randonneurs.
 * Opérations requises par UC-02 et UC-05 (Saad). Priso y ajoute celles de UC-07 et de la certification.
 */
interface HikerFacade {
    fun registerHiker(
        email: String, fullName: String, phone: String, address: String, birthDate: LocalDate,
        emergencyContactName: String, emergencyContactPhone: String, skillLevel: String,
        passwordHash: String, waiverAccepted: Boolean, guardianName: String?
    ): String

    fun getHiker(hikerId: String): Hiker
    fun findHiker(hikerId: String): Hiker?
}

class HikerFacadeImpl(
    private val factory: HikerFactory,
    private val repository: HikerRepository,
    private val emitter: DomainEventEmitter,
    private val clock: Clock
) : HikerFacade {

    override fun registerHiker(
        email: String, fullName: String, phone: String, address: String, birthDate: LocalDate,
        emergencyContactName: String, emergencyContactPhone: String, skillLevel: String,
        passwordHash: String, waiverAccepted: Boolean, guardianName: String?
    ): String {
        if (repository.existsById(email)) throw DomainRuleViolation("Courriel déjà utilisé")
        if (!waiverAccepted) throw DomainRuleViolation("La décharge doit être acceptée")
        val today = LocalDate.now(clock)
        val isMinor = birthDate.plusYears(18).isAfter(today)
        if (isMinor && guardianName.isNullOrBlank()) {
            throw DomainRuleViolation("Un mineur doit avoir l'accord de son tuteur légal")
        }
        val hiker = factory.createHiker(
            NewHikerData(
                email, fullName, phone, address, birthDate,
                EmergencyContact(emergencyContactName, emergencyContactPhone),
                SkillLevel.fromLabel(skillLevel), passwordHash,
                Waiver(clock.instant(), if (isMinor) guardianName else null)
            )
        )
        repository.save(hiker)
        emitter.emit(HikerRegistered(hiker.id, clock.instant()))
        return hiker.id
    }

    override fun getHiker(hikerId: String): Hiker =
        repository.findById(hikerId) ?: throw DomainRuleViolation("Randonneur introuvable : $hikerId")

    override fun findHiker(hikerId: String): Hiker? = repository.findById(hikerId)
}
