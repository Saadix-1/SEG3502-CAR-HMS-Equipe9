package ca.cairn.carhms.contracts

import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikers.HikerRegistered
import ca.cairn.carhms.domain.hikers.MembershipStatus
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When

/** Définitions d'étapes — UC-02 Enregistrer un randonneur (register_hiker.feature). */
class RegisterHikerSteps {
    private val world = SaadWorld()
    private val email = "nouveau@cairn.ca"
    private var createdId: String? = null
    private var error: Exception? = null

    @Given("^(?:que |qu')?un membre possède un code d'invitation valide$")
    fun unMembrePossedeUnCodeValide() {
        world.invitations.validCodes += SaadWorld.VALID_CODE
    }

    @Given("^(?:que |qu')?son adresse courriel n'est pas utilisée$")
    fun sonCourrielNestPasUtilise() {
        expect(world.hikerRepository.findById(email) == null) { "Le courriel est déjà utilisé" }
    }

    @When("^(?:que |qu')?il soumet ses informations et accepte la décharge$")
    fun ilSoumetSesInformations() {
        createdId = world.registerHiker.registerHiker(world.validRegistrationQuery(email, "1990-03-15", null))
    }

    @Then("^(?:que |qu')?un compte randonneur est créé avec une adhésion active$")
    fun unCompteEstCree() {
        val hiker = world.hikerRepository.findById(email)
        expect(createdId == email && hiker != null) { "Le compte n'a pas été créé" }
        expect(hiker!!.membershipStatus == MembershipStatus.ACTIVE) { "Adhésion non active" }
        expect(hiker.passwordHash != "Secret123!") { "Le mot de passe doit être haché" }
        expect(world.events.ofType<HikerRegistered>().single().hikerId == email) { "Événement HikerRegistered manquant" }
    }

    @Given("^(?:que |qu')?un membre de moins de 18 ans possède un code valide$")
    fun unMineurPossedeUnCode() {
        world.invitations.validCodes += SaadWorld.VALID_CODE
    }

    @When("^(?:que |qu')?il soumet son inscription sans accord du tuteur légal$")
    fun ilSoumetSansTuteur() {
        val birthDate = world.now.toLocalDate().minusYears(15).toString()
        try {
            world.registerHiker.registerHiker(world.validRegistrationQuery(email, birthDate, guardian = null))
        } catch (e: DomainRuleViolation) {
            error = e
        }
    }

    @Then("^(?:que |qu')?l'enregistrement est refusé$")
    fun lEnregistrementEstRefuse() {
        expect(error != null) { "L'enregistrement aurait dû être refusé" }
        expect(world.hikerRepository.count() == 0) { "Aucun compte ne doit être créé" }
        expect(world.events.events.isEmpty()) { "Aucun événement ne doit être émis" }
    }
}
