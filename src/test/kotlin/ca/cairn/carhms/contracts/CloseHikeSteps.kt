package ca.cairn.carhms.contracts

import ca.cairn.carhms.application.dtos.queries.CloseHikeQuery
import ca.cairn.carhms.domain.hikes.HikeStatus
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Etantdonnéque
import io.cucumber.java.fr.Quand
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue

class CloseHikeSteps {

    private val world = SaadWorld()
    private lateinit var hikeId: String

    private fun createHike() {
        hikeId = world.givenHike("Randonnée de test")
    }

    private fun reachRegistrationDeadline() {
        val deadline = world.hikeFacade.getHike(hikeId).schedule.registrationDeadline
        world.clock.setTo(deadline)
    }

    private fun processAutomaticClosure() {
        val processingDateTime = world.hikeFacade
            .getHike(hikeId).schedule.registrationDeadline

        world.closeHike.closeHike(
            CloseHikeQuery(
                hikeId = hikeId,
                closureDateTime = processingDateTime.toString()
            )
        )
    }

    @Etantdonnéque("une randonnée ouverte a atteint sa date limite d'inscription")
    fun randonneeOuverteDateLimiteAtteinte() {
        createHike()
        reachRegistrationDeadline()
    }

    @Etantdonnéque("la randonnée n'est ni annulée ni déjà fermée")
    fun randonneeNiAnnuleeNiFermee() {
        assertEquals(
            HikeStatus.OUVERTE,
            world.hikeFacade.getHike(hikeId).status
        )
    }

    @Quand("le système traite la fermeture automatique")
    fun systemeTraiteFermeture() {
        processAutomaticClosure()
    }

    @Alors("le statut de la randonnée devient fermée")
    fun statutDevientFermee() {
        assertEquals(
            HikeStatus.FERMEE,
            world.hikeFacade.getHike(hikeId).status
        )
    }

    @Alors("la transition est enregistrée dans l'historique")
    fun transitionEnregistree() {
        val history = world.hikeFacade.getHike(hikeId).history

        assertEquals(2, history.size)
        assertEquals(HikeStatus.FERMEE, history.last().to)
    }

    @Etantdonnéque("une randonnée est déjà annulée")
    fun randonneeDejaAnnulee() {
        createHike()

        world.hikeFacade.cancelHike(
            hikeId,
            SaadWorld.ORGANIZER
        )

        reachRegistrationDeadline()
    }

    @Alors("le statut de la randonnée reste annulée")
    fun statutResteAnnule() {
        assertEquals(
            HikeStatus.ANNULEE,
            world.hikeFacade.getHike(hikeId).status
        )

        assertEquals(
            2,
            world.hikeFacade.getHike(hikeId).history.size
        )
    }
}
