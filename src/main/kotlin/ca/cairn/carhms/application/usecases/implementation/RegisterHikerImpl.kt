package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.dtos.queries.RegisterHikerQuery
import ca.cairn.carhms.application.services.InvitationCodeService
import ca.cairn.carhms.application.services.PasswordEncoder
import ca.cairn.carhms.application.usecases.RegisterHiker
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikers.HikerFacade
import java.time.LocalDate

/** UC-02 — Enregistrer un randonneur. Retourne l'identifiant (courriel) du randonneur créé. */
class RegisterHikerImpl(
    private val invitationCodeService: InvitationCodeService,
    private val passwordEncoder: PasswordEncoder,
    private val hikerFacade: HikerFacade
) : RegisterHiker {

    override fun registerHiker(query: RegisterHikerQuery): String {
        if (!invitationCodeService.isValid(query.invitationCode)) {
            throw DomainRuleViolation("Code d'invitation invalide")
        }
        return hikerFacade.registerHiker(
            email = query.email,
            fullName = query.fullName,
            phone = query.phone,
            address = query.address,
            birthDate = LocalDate.parse(query.birthDate),
            emergencyContactName = query.emergencyContactName,
            emergencyContactPhone = query.emergencyContactPhone,
            skillLevel = query.skillLevel,
            passwordHash = passwordEncoder.encode(query.password),
            waiverAccepted = query.waiverAccepted,
            guardianName = query.guardianName
        )
    }
}
