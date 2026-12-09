package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.dtos.queries.SendHikeReminderQuery
import ca.cairn.carhms.application.services.EmailService
import ca.cairn.carhms.application.services.ReminderHistory
import ca.cairn.carhms.application.services.WeatherForecastService
import ca.cairn.carhms.application.usecases.SendHikeReminder
import ca.cairn.carhms.domain.hikes.HikeStatus
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.hikers.HikerFacade
import ca.cairn.carhms.domain.registrations.RegistrationFacade
import java.time.LocalDateTime

class SendHikeReminderImpl(
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val hikerFacade: HikerFacade,
    private val emailService: EmailService,
    private val weatherService: WeatherForecastService,
    private val reminderHistory: ReminderHistory
) : SendHikeReminder {

    override fun sendHikeReminder(query: SendHikeReminderQuery) {
        val hike = hikeFacade.getHike(query.hikeId)

        // Une randonnée fermée aux inscriptions peut encore avoir lieu.
        // Seules les randonnées annulées sont exclues des rappels.
        if (hike.status == HikeStatus.ANNULEE) {
            return
        }

        // Éviter les envois en double.
        if (reminderHistory.hasBeenSent(query.hikeId)) {
            return
        }

        val reminderDateTime = LocalDateTime.parse(query.reminderDateTime)

        // Le rappel doit être envoyé la veille du départ.
        if (reminderDateTime.toLocalDate() != hike.schedule.start.minusDays(1).toLocalDate()) {
            return
        }

        val forecast = try {
            weatherService.forecastFor(hike.trail.trailName)
        } catch (exception: Exception) {
            "Les prévisions météorologiques sont indisponibles."
        }

        val participants = registrationFacade.activeHikerIds(query.hikeId)

        participants.forEach { hikerId ->
            val hiker = hikerFacade.getHiker(hikerId)

            val subject = "Rappel : randonnée ${hike.title} demain"

            val body = """
                Bonjour ${hiker.fullName},

                Nous vous rappelons que votre randonnée "${hike.title}" est prévue pour demain.

                Sentier : ${hike.trail.trailName}
                Départ : ${hike.schedule.start}

                Météo : $forecast

                Bonne randonnée !
                L'équipe Cairn
            """.trimIndent()

            emailService.send(hiker.id, subject, body)
        }

        // Enregistrer seulement après le traitement des participants.
        reminderHistory.markAsSent(query.hikeId)
    }
}
