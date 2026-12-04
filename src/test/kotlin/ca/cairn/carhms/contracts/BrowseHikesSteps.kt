package ca.cairn.carhms.contracts

import ca.cairn.carhms.application.dtos.queries.BrowseHikesQuery
import ca.cairn.carhms.application.dtos.queries.HikeSummary
import ca.cairn.carhms.application.dtos.queries.SignUpForHikeQuery
import ca.cairn.carhms.domain.hikes.Difficulty
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When

/** Définitions d'étapes — UC-01 Parcourir les randonnées (browse_hikes.feature). */
class BrowseHikesSteps {
    private val world = SaadWorld()
    private val openHikeIds = mutableListOf<String>()
    private var results: List<HikeSummary> = emptyList()

    @Given("^(?:que |qu')?des randonnées ouvertes existent$")
    fun desRandonneesOuvertesExistent() {
        world.givenHiker(SaadWorld.ORGANIZER, name = "Olivia Organisatrice", skill = "expert")
        val later = world.givenHike("Crête du Mont King", start = world.now.plusDays(10))
        val sooner = world.givenHike("Lac Pink", start = world.now.plusDays(4))
        val cancelled = world.givenHike("Randonnée annulée", start = world.now.plusDays(5))
        world.hikeFacade.cancelHike(cancelled, SaadWorld.ORGANIZER)
        world.givenHiker("ali@cairn.ca")
        world.signUpForHike.signUpForHike(SignUpForHikeQuery("ali@cairn.ca", sooner))
        openHikeIds += listOf(sooner, later)
    }

    @Given("^(?:que |qu')?des randonnées ouvertes de plusieurs difficultés existent$")
    fun desRandonneesDePlusieursDifficultes() {
        world.givenHiker(SaadWorld.ORGANIZER, name = "Olivia Organisatrice", skill = "expert")
        world.givenHike("Promenade du Lac Mulvihill", difficulty = Difficulty.FACILE)
        world.givenHike("Sentier des Loups", difficulty = Difficulty.DIFFICILE)
        world.givenHike("Boucle Champlain", difficulty = Difficulty.FACILE, start = world.now.plusDays(3))
        world.givenHike("Mont King", difficulty = Difficulty.MODERE)
    }

    @When("^(?:que |qu')?un visiteur demande la liste des randonnées$")
    fun unVisiteurDemandeLaListe() {
        results = world.browseHikes.browseHikes(BrowseHikesQuery())
    }

    @When("^(?:que |qu')?un visiteur recherche les randonnées de difficulté \"([^\"]*)\"$")
    fun unVisiteurRechercheParDifficulte(difficulty: String) {
        results = world.browseHikes.browseHikes(BrowseHikesQuery(difficulty = difficulty))
    }

    @Then("^(?:que |qu')?seules les randonnées ouvertes sont affichées par date croissante$")
    fun seulesLesOuvertesParDate() {
        expect(results.map { it.hikeId } == openHikeIds) { "Attendu $openHikeIds, obtenu ${results.map { it.hikeId }}" }
        expect(results.zipWithNext().all { (a, b) -> a.startDateTime <= b.startDateTime }) { "Tri par date incorrect" }
    }

    @Then("^(?:que |qu')?chaque résultat affiche le sentier, l'organisateur et les places restantes$")
    fun chaqueResultatAfficheLesInformations() {
        expect(results.all { it.trailName.isNotBlank() }) { "Sentier manquant" }
        expect(results.all { it.organizerName == "Olivia Organisatrice" }) { "Organisateur incorrect : $results" }
        val places = results.associate { it.hikeId to it.remainingPlaces }
        expect(places[openHikeIds[0]] == 9 && places[openHikeIds[1]] == 10) { "Places restantes incorrectes : $places" }
    }

    @Then("^(?:que |qu')?seules les randonnées ouvertes de difficulté \"([^\"]*)\" sont retournées$")
    fun seulesLesRandonneesDeDifficulte(difficulty: String) {
        expect(results.size == 2) { "Attendu 2 randonnées, obtenu ${results.size}" }
        expect(results.all { Difficulty.fromLabel(it.difficulty) == Difficulty.fromLabel(difficulty) }) { "Difficulté incorrecte : $results" }
        expect(results.first().title == "Boucle Champlain") { "Les résultats doivent être triés par date" }
    }
}
