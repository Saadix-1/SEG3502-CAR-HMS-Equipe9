
package ca.cairn.carhms.contracts

import ca.cairn.carhms.application.dtos.queries.CancelHikeQuery
import ca.cairn.carhms.domain.hikes.HikeStatus
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Etantdonnéque
import io.cucumber.java.fr.Quand
import java.time.temporal.ChronoUnit
import org.junit.jupiter.api.Assertions.*

class CancelHikeSteps {

    private val world = SaadWorld()
    private val hikeId = "H-1"
    private val organizerEmail = "organisateur@cairn.ca"

    private var cancellationRejected = false

    private fun createHike(start: java.time.LocalDateTime) {
        world.givenHike(
            title = "Randonnée de test",
            start = start,
            organizerId = organizerEmail
        )
    }

    private fun registerParticipant() {
        val participantId = world.givenHiker("participant@cairn.ca")
        world.registrationFacade.signUp(hikeId, participantId, 10)
    }

    private fun cancelHike() {
        try {
            world.cancelHike.cancelHike(
                CancelHikeQuery(
                    hikeId = hikeId,
                    organizerEmail = organizerEmail,
                    cancellationReason = "Conditions météorologiques défavorables"
                )
            )
        } catch (exception: Exception) {
            cancellationRejected = true
        }
    }

    @Etantdonnéque("une randonnée existe et n'a pas encore commencé")
    fun uneRandonneeExiste() {
        createHike(world.now.plusDays(2))
        registerParticipant()
    }

    @Etantdonnéque("l'acteur est autorisé à l'annuler")
    fun acteurAutorise() {
        // L'organisateur est celui qui a créé la randonnée.
    }

    @Quand("l'acteur confirme l'annulation")
    fun acteurConfirmeAnnulation() {
        cancelHike()
    }

    @Alors("le statut de la randonnée devient annulée")
    fun statutDevientAnnule() {
        assertFalse(cancellationRejected)
        assertEquals(
            HikeStatus.ANNULEE,
            world.hikeFacade.getHike(hikeId).status
        )
    }

    @Alors("l'identité de l'acteur et la date de l'annulation sont enregistrées")
    fun identiteEtDateEnregistrees() {
        val hike = world.hikeFacade.getHike(hikeId)
        val transition = hike.history.last()

        assertEquals(organizerEmail, transition.by)
        assertNotNull(transition.at)
    }

    @Alors("les participants concernés sont avisés")
    fun participantsSontAvises() {
        assertTrue(
            world.emails.sent.isNotEmpty(),
            "Aucun courriel n'a été envoyé aux participants"
        )
    }

    @Etantdonnéque("une randonnée a déjà commencé")
    fun randonneeDejaCommencee() {
        createHike(world.now.minusHours(1))
    }

    @Quand("un organisateur tente de l'annuler")
    fun organisateurTenteAnnulation() {
        cancelHike()
    }

    @Alors("l'annulation est refusée")
    fun annulationEstRefusee() {
        assertTrue(cancellationRejected)
    }

    @Etantdonnéque("une randonnée peut être annulée")
    fun randonneePeutEtreAnnulee() {
        createHike(world.now.plusDays(2))
        registerParticipant()
    }

    @Etantdonnéque("le service de messagerie est indisponible")
    fun messagerieIndisponible() {
        world.emails.available = false
    }

    @Alors("la notification est prévue pour une nouvelle tentative")
    fun notificationPrevuePourNouvelleTentative() {
        assertEquals(
            HikeStatus.ANNULEE,
            world.hikeFacade.getHike(hikeId).status
        )
        assertTrue(
            world.retryQueue.pending.isNotEmpty(),
            "La notification aurait dû être placée dans la file de nouvelle tentative"
        )
    }
}
