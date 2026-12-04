package ca.cairn.carhms.contracts

import ca.cairn.carhms.application.dtos.queries.CancelSignUpQuery
import ca.cairn.carhms.application.dtos.queries.SignUpForHikeQuery
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikes.HikeStatus
import ca.cairn.carhms.domain.registrations.RegistrationCancelled
import ca.cairn.carhms.domain.registrations.RegistrationStatus
import ca.cairn.carhms.domain.registrations.WaitlistedHikerPromoted
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When

/** Définitions d'étapes — UC-06 Annuler une inscription (cancel_sign_up.feature). */
class CancelSignUpSteps {
    private val world = SaadWorld()
    private val confirmed = "confirme@cairn.ca"
    private val waiting = "attente@cairn.ca"
    private lateinit var hikeId: String
    private lateinit var confirmedRegistrationId: String
    private var error: Exception? = null

    @Given("^(?:que |qu')?une randonnée complète a une inscription confirmée et une liste d'attente$")
    fun uneRandonneeCompleteAvecListeDAttente() {
        hikeId = world.givenHike("Mont King", capacity = 1)
        world.givenHiker(confirmed)
        world.givenHiker(waiting)
        world.signUpForHike.signUpForHike(SignUpForHikeQuery(confirmed, hikeId))
        world.signUpForHike.signUpForHike(SignUpForHikeQuery(waiting, hikeId))
        confirmedRegistrationId = world.registrationRepository.findActive(hikeId, confirmed)!!.id
        expect(world.hikeFacade.getHike(hikeId).status == HikeStatus.COMPLETE) { "La randonnée devrait être complète" }
    }

    @Given("^(?:que |qu')?la date limite d'inscription n'est pas passée$")
    fun laDateLimiteNestPasPassee() {
        expect(world.hikeFacade.getHike(hikeId).isBeforeDeadline(world.now)) { "La date limite est déjà passée" }
    }

    @When("^(?:que |qu')?le randonneur confirmé annule son inscription$")
    fun leRandonneurConfirmeAnnule() {
        world.cancelSignUp.cancelSignUp(CancelSignUpQuery(confirmed, hikeId))
    }

    @Then("^(?:que |qu')?son inscription devient annulée$")
    fun sonInscriptionDevientAnnulee() {
        val registration = world.registrationRepository.findById(confirmedRegistrationId)!!
        expect(registration.status == RegistrationStatus.ANNULEE) { "L'inscription n'est pas annulée" }
        expect(world.events.ofType<RegistrationCancelled>().any { it.hikerId == confirmed }) { "Événement RegistrationCancelled manquant" }
    }

    @Then("^(?:que |qu')?le premier randonneur en attente devient confirmé$")
    fun lePremierEnAttenteDevientConfirme() {
        expect(world.registrationRepository.findActive(hikeId, waiting)?.status == RegistrationStatus.CONFIRMEE) { "Promotion non effectuée" }
        expect(world.events.ofType<WaitlistedHikerPromoted>().any { it.hikerId == waiting }) { "Événement WaitlistedHikerPromoted manquant" }
        expect(world.hikeFacade.getHike(hikeId).status == HikeStatus.COMPLETE) { "La randonnée doit rester complète" }
    }

    @Then("^(?:que |qu')?ce dernier reçoit une notification$")
    fun ceDernierRecoitUneNotification() {
        expect(world.emails.sent.any { it.to == waiting && it.subject == "Place confirmée" }) { "Notification de promotion manquante" }
    }

    @Given("^(?:que |qu')?la date limite d'inscription est passée$")
    fun laDateLimiteEstPassee() {
        hikeId = world.givenHike("Lac Pink")
        world.givenHiker(confirmed)
        world.signUpForHike.signUpForHike(SignUpForHikeQuery(confirmed, hikeId))
        val deadline = world.hikeFacade.getHike(hikeId).schedule.registrationDeadline
        world.clock.setTo(deadline.plusHours(1))
    }

    @When("^(?:que |qu')?un randonneur demande l'annulation de son inscription$")
    fun unRandonneurDemandeLAnnulation() {
        try {
            world.cancelSignUp.cancelSignUp(CancelSignUpQuery(confirmed, hikeId))
        } catch (e: DomainRuleViolation) {
            error = e
        }
    }

    @Then("^(?:que |qu')?la demande est refusée$")
    fun laDemandeEstRefusee() {
        expect(error != null) { "L'annulation aurait dû être refusée" }
        expect(world.registrationRepository.findActive(hikeId, confirmed)?.status == RegistrationStatus.CONFIRMEE) { "L'inscription ne doit pas changer" }
        expect(world.events.ofType<RegistrationCancelled>().isEmpty()) { "Aucun événement d'annulation ne doit être émis" }
    }
}
