
package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.dtos.queries.CancelHikeQuery
import ca.cairn.carhms.application.services.EmailService
import ca.cairn.carhms.application.services.NotificationRetryQueue
import ca.cairn.carhms.application.services.PendingNotification
import ca.cairn.carhms.application.usecases.CancelHike
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.registrations.RegistrationFacade

class CancelHikeImpl(
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val emailService: EmailService,
    private val retryQueue: NotificationRetryQueue
) : CancelHike {

    override fun cancelHike(query: CancelHikeQuery) {
        if (query.cancellationReason.isBlank()) {
            throw DomainRuleViolation("Le motif d'annulation est obligatoire")
        }

        val hike = hikeFacade.getHike(query.hikeId)

        if (!hike.organizerId.equals(query.organizerEmail, ignoreCase = true)) {
            throw DomainRuleViolation(
                "Seul l'organisateur peut annuler cette randonnée"
            )
        }

        // L'annulation est enregistrée avant l'envoi des notifications.
        hikeFacade.cancelHike(query.hikeId, query.organizerEmail)

        val participants = registrationFacade.activeHikerIds(query.hikeId)

        participants.forEach { participantEmail ->
            val notification = PendingNotification(
                recipient = participantEmail,
                subject = "Annulation de la randonnée : ${hike.title}",
                body = """
                    Bonjour,

                    La randonnée "${hike.title}" a été annulée.

                    Motif : ${query.cancellationReason}

                    Nous sommes désolés pour ce désagrément.
                """.trimIndent()
            )

            try {
                emailService.send(
                    notification.recipient,
                    notification.subject,
                    notification.body
                )
            } catch (exception: Exception) {
                // L'annulation reste effective même si le courriel échoue.
                retryQueue.enqueue(notification)
            }
        }
    }
}
