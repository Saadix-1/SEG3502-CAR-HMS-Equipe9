package ca.cairn.carhms.contracts

import ca.cairn.carhms.application.dtos.queries.SignUpForHikeQuery
import ca.cairn.carhms.domain.hikes.HikeBecameFull
import ca.cairn.carhms.domain.hikes.HikeStatus
import ca.cairn.carhms.domain.registrations.HikerSignedUp
import ca.cairn.carhms.domain.registrations.HikerWaitlisted
import ca.cairn.carhms.domain.registrations.RegistrationStatus
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When

/** Définitions d'étapes — UC-05 S'inscrire à une randonnée (sign_up_for_hike.feature). */
class SignUpForHikeSteps {
    private val world = SaadWorld()
    private val hiker = "marc@cairn.ca"
    private lateinit var hikeId: String
    private var answer: String? = null

    @Given("^(?:que |qu')?un randonneur connecté a une adhésion active$")
    fun unRandonneurActif() {
        world.givenHiker(hiker, skill = "intermédiaire")
        expect(world.hikerFacade.getHiker(hiker).hasActiveMembership) { "Adhésion inactive" }
    }

    @Given("^(?:que |qu')?la randonnée est ouverte et adaptée à son niveau$")
    fun laRandonneeEstAdaptee() {
        hikeId = world.givenHike("Mont King") // modéré <= intermédiaire
    }

    @Given("^(?:que |qu')?une place est disponible$")
    fun unePlaceEstDisponible() {
        expect(world.registrationFacade.confirmedCount(hikeId) < world.hikeFacade.getHike(hikeId).capacity.max) { "Aucune place" }
    }

    @Given("^(?:que |qu')?une randonnée ouverte ne possède qu'une place libre$")
    fun uneSeulePlaceLibre() {
        hikeId = world.givenHike("Lac Pink", capacity = 2)
        world.givenHiker("deja@cairn.ca")
        world.signUpForHike.signUpForHike(SignUpForHikeQuery("deja@cairn.ca", hikeId))
    }

    @Given("^(?:que |qu')?une randonnée est complète et accepte la liste d'attente$")
    fun uneRandonneeComplete() {
        hikeId = world.givenHike("Crête Wolf", capacity = 1)
        world.givenHiker("premier@cairn.ca")
        world.signUpForHike.signUpForHike(SignUpForHikeQuery("premier@cairn.ca", hikeId))
        expect(world.hikeFacade.getHike(hikeId).status == HikeStatus.COMPLETE) { "La randonnée devrait être complète" }
    }

    @When("^(?:que |qu')?il confirme son inscription$")
    fun ilConfirmeSonInscription() {
        answer = world.signUpForHike.signUpForHike(SignUpForHikeQuery(hiker, hikeId))
    }

    @When("^(?:que |qu')?un randonneur admissible confirme son inscription$")
    fun unRandonneurAdmissibleConfirme() {
        world.givenHiker(hiker, skill = "avancé")
        answer = world.signUpForHike.signUpForHike(SignUpForHikeQuery(hiker, hikeId))
    }

    @Then("^(?:que |qu')?son inscription est confirmée$")
    fun sonInscriptionEstConfirmee() {
        expect(answer == "CONFIRMEE") { "Réponse attendue CONFIRMEE, obtenu $answer" }
        expect(world.registrationRepository.findActive(hikeId, hiker)?.status == RegistrationStatus.CONFIRMEE) { "Inscription non confirmée" }
        expect(world.events.ofType<HikerSignedUp>().any { it.hikerId == hiker }) { "Événement HikerSignedUp manquant" }
    }

    @Then("^(?:que |qu')?un courriel de confirmation est demandé$")
    fun unCourrielDeConfirmation() {
        expect(world.emails.sent.any { it.to == hiker && it.subject.contains("confirmée") }) { "Courriel de confirmation manquant" }
    }

    @Then("^(?:que |qu')?la randonnée devient complète$")
    fun laRandonneeDevientComplete() {
        expect(world.hikeFacade.getHike(hikeId).status == HikeStatus.COMPLETE) { "La randonnée n'est pas complète" }
        expect(world.events.ofType<HikeBecameFull>().any { it.hikeId == hikeId }) { "Événement HikeBecameFull manquant" }
    }

    @Then("^(?:que |qu')?son inscription est placée en liste d'attente$")
    fun sonInscriptionEnAttente() {
        val registration = world.registrationRepository.findActive(hikeId, hiker)
        expect(registration?.status == RegistrationStatus.EN_ATTENTE) { "Inscription non placée en attente" }
        expect(world.events.ofType<HikerWaitlisted>().any { it.hikerId == hiker }) { "Événement HikerWaitlisted manquant" }
    }

    @Then("^(?:que |qu')?sa position lui est communiquée$")
    fun saPositionEstCommuniquee() {
        expect(answer == "EN_ATTENTE:1") { "Réponse attendue EN_ATTENTE:1, obtenu $answer" }
        expect(world.emails.sent.any { it.to == hiker && it.body.contains("position 1") }) { "Position non communiquée par courriel" }
    }
}
