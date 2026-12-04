package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.dtos.queries.SignUpForHikeQuery
import ca.cairn.carhms.application.services.EmailService
import ca.cairn.carhms.application.usecases.SignUpForHike
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikers.HikerFacade
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.hikes.HikeStatus
import ca.cairn.carhms.domain.registrations.RegistrationFacade
import ca.cairn.carhms.domain.registrations.RegistrationStatus

/**
 * UC-05 — S'inscrire à une randonnée.
 * Retourne « CONFIRMEE » ou « EN_ATTENTE:<rang> ».
 */
class SignUpForHikeImpl(
    private val hikerFacade: HikerFacade,
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val emailService: EmailService
) : SignUpForHike {

    override fun signUpForHike(query: SignUpForHikeQuery): String {
        val hiker = hikerFacade.getHiker(query.hikerEmail)
        if (!hiker.hasActiveMembership) throw DomainRuleViolation("Adhésion inactive")

        val hike = hikeFacade.checkAcceptsSignUps(query.hikeId)
        if (hike.difficulty.rank > hiker.skillLevel.rank) {
            throw DomainRuleViolation("La difficulté dépasse le niveau du randonneur")
        }

        val result = registrationFacade.signUp(hike.id, hiker.id, hike.capacity.max)
        if (result.capacityReached && hike.status == HikeStatus.OUVERTE) {
            hikeFacade.markFull(hike.id)
        }

        val answer = if (result.status == RegistrationStatus.CONFIRMEE) {
            notify(hiker.id, "Inscription confirmée", "Votre inscription à « ${hike.title} » est confirmée.")
            "CONFIRMEE"
        } else {
            notify(hiker.id, "Liste d'attente", "Vous êtes en position ${result.waitlistPosition} pour « ${hike.title} ».")
            "EN_ATTENTE:${result.waitlistPosition}"
        }
        return answer
    }

    /** H6 : une panne de courriel n'annule pas l'inscription (réessai géré hors de ce cas). */
    private fun notify(to: String, subject: String, body: String) {
        try {
            emailService.send(to, subject, body)
        } catch (_: Exception) {
        }
    }
}
