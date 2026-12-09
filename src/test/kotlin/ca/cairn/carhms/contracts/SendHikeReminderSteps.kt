package ca.cairn.carhms.contracts

import ca.cairn.carhms.application.dtos.queries.SendHikeReminderQuery
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Etantdonnéque
import io.cucumber.java.fr.Quand
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import java.time.LocalDateTime

class SendHikeReminderSteps {

    private val world = SaadWorld()
    private lateinit var hikeId: String

    private fun prepareHikeForTomorrow() {
        val start = world.now.plusDays(1)
        hikeId = world.givenHike(
            title = "Randonnée de test",
            start = start
        )

        val hikerId = world.givenHiker("participant@cairn.ca")
        world.registrationFacade.signUp(hikeId, hikerId, 10)
    }

    private fun processReminder() {
        world.sendHikeReminder.sendHikeReminder(
            SendHikeReminderQuery(
                hikeId = hikeId,
                reminderDateTime = world.now.toString()
            )
        )
    }

    @Etantdonnéque("une randonnée est prévue pour le lendemain")
    fun randonneePrevuePourDemain() {
        prepareHikeForTomorrow()
    }

    @Etantdonnéque("la randonnée n'est pas annulée")
    fun randonneePasAnnulee() {
        assertTrue(
            world.hikeFacade.getHike(hikeId).status.name != "ANNULEE"
        )
    }

    @Quand("le système prépare et envoie les rappels")
    fun systemePrepareEtEnvoieRappels() {
        processReminder()
    }

    @Alors("les participants concernés reçoivent un rappel")
    fun participantsReçoiventRappel() {
        assertEquals(1, world.emails.sent.size)
        assertEquals(
            "participant@cairn.ca",
            world.emails.sent.first().to
        )
        assertTrue(
            world.emails.sent.first().subject.contains("Rappel")
        )
    }

    @Etantdonnéque("le service météorologique est indisponible")
    fun serviceMeteoIndisponible() {
        world.weather.available = false
    }

    @Alors("le rappel indique que les prévisions météorologiques sont indisponibles")
    fun rappelIndiqueMeteoIndisponible() {
        assertEquals(1, world.emails.sent.size)
        assertTrue(
            world.emails.sent.first().body.contains(
                "Les prévisions météorologiques sont indisponibles."
            )
        )
    }

    @Etantdonnéque("un rappel a déjà été envoyé pour cette randonnée")
    fun rappelDejaEnvoye() {
        prepareHikeForTomorrow()
        processReminder()

        assertEquals(1, world.emails.sent.size)
    }

    @Quand("le système traite de nouveau les rappels")
    fun systemeTraiteDeNouveauRappels() {
        processReminder()
    }

    @Alors("aucun doublon n'est envoyé")
    fun aucunDoublonEnvoye() {
        assertEquals(1, world.emails.sent.size)
    }

    @Et("la randonnée est fermée aux inscriptions")
    fun randonneeFermeeAuxInscriptions() {
        world.hikeFacade.closeHike(hikeId)

        assertEquals(
            "FERMEE",
            world.hikeFacade.getHike(hikeId).status.name
        )
    }

}
