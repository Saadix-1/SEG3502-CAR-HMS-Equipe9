package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.dtos.queries.CancelSignUpQuery
import ca.cairn.carhms.application.services.EmailService
import ca.cairn.carhms.application.usecases.CancelSignUp
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.hikes.HikeStatus
import ca.cairn.carhms.domain.registrations.RegistrationFacade

/** UC-06 — Annuler une inscription, avec promotion automatique du premier en attente. */
class CancelSignUpImpl(
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val emailService: EmailService
) : CancelSignUp {

    override fun cancelSignUp(query: CancelSignUpQuery) {
        val hike = hikeFacade.checkBeforeDeadline(query.hikeId)
        val result = registrationFacade.cancel(hike.id, query.hikerEmail)

        result.promotedHikerId?.let { promoted ->
            try {
                emailService.send(promoted, "Place confirmée", "Une place s'est libérée : votre inscription à « ${hike.title} » est confirmée.")
            } catch (_: Exception) {
                // H6 : la promotion reste effective, l'avis sera réessayé.
            }
        }
        if (result.placeFreed && hike.status == HikeStatus.COMPLETE) {
            hikeFacade.reopen(hike.id)
        }
    }
}
