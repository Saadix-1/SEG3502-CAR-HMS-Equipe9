package ca.cairn.carhms.infrastructure.web

import ca.cairn.carhms.application.dtos.queries.BrowseHikesQuery
import ca.cairn.carhms.application.dtos.queries.CancelSignUpQuery
import ca.cairn.carhms.application.dtos.queries.HikeSummary
import ca.cairn.carhms.application.dtos.queries.MyRegistration
import ca.cairn.carhms.application.dtos.queries.RegisterHikerQuery
import ca.cairn.carhms.application.dtos.queries.SignUpForHikeQuery
import ca.cairn.carhms.application.usecases.BrowseHikes
import ca.cairn.carhms.application.usecases.CancelSignUp
import ca.cairn.carhms.application.usecases.ListMyRegistrations
import ca.cairn.carhms.application.usecases.RegisterHiker
import ca.cairn.carhms.application.usecases.SignUpForHike
import org.springframework.http.HttpStatus
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

data class SignUpResponse(val status: String, val waitlistPosition: Int?)

data class RegisteredHikerResponse(val email: String)

/**
 * Adaptateur web des commandes UC-01, UC-05 et UC-06.
 * Les contrôleurs n'appellent que les commandes de la couche application (jamais les dépôts ni le domaine).
 * Chaque commande s'exécute dans une transaction.
 */
@RestController
@RequestMapping("/api/hikes")
class HikeController(
    private val browseHikes: BrowseHikes,
    private val signUpForHike: SignUpForHike,
    private val cancelSignUp: CancelSignUp,
    private val tx: TransactionTemplate
) {

    /** UC-01 Parcourir les randonnées (public). Si l'utilisateur est connecté, l'adéquation à son niveau est indiquée. */
    @GetMapping
    fun browse(
        @RequestParam(required = false) trailName: String?,
        @RequestParam(required = false) date: String?,
        @RequestParam(required = false) difficulty: String?,
        principal: Principal?
    ): List<HikeSummary> = tx.execute {
        browseHikes.browseHikes(
            BrowseHikesQuery(
                trailName = trailName?.takeIf { it.isNotBlank() },
                date = date?.takeIf { it.isNotBlank() },
                difficulty = difficulty?.takeIf { it.isNotBlank() },
                hikerEmail = principal?.name
            )
        )
    } ?: emptyList()

    /** UC-05 S'inscrire à une randonnée (randonneur connecté). */
    @PostMapping("/{hikeId}/registrations")
    fun signUp(@PathVariable hikeId: String, principal: Principal): SignUpResponse {
        val answer = tx.execute { signUpForHike.signUpForHike(SignUpForHikeQuery(principal.name, hikeId)) }!!
        return if (answer.startsWith("EN_ATTENTE:")) {
            SignUpResponse("EN_ATTENTE", answer.substringAfter(":").toIntOrNull())
        } else {
            SignUpResponse(answer, null)
        }
    }

    /** UC-06 Annuler son inscription. */
    @DeleteMapping("/{hikeId}/registrations/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun cancel(@PathVariable hikeId: String, principal: Principal) {
        tx.executeWithoutResult { cancelSignUp.cancelSignUp(CancelSignUpQuery(principal.name, hikeId)) }
    }
}

/** Adaptateur web de UC-02 (public, avec code d'invitation) et de la vue « Mes inscriptions ». */
@RestController
@RequestMapping("/api")
class HikerController(
    private val registerHiker: RegisterHiker,
    private val listMyRegistrations: ListMyRegistrations,
    private val tx: TransactionTemplate
) {

    @PostMapping("/hikers")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@RequestBody query: RegisterHikerQuery): RegisteredHikerResponse {
        val normalized = query.copy(email = query.email.trim().lowercase())
        val id = tx.execute { registerHiker.registerHiker(normalized) }!!
        return RegisteredHikerResponse(id)
    }

    @GetMapping("/me/registrations")
    fun myRegistrations(principal: Principal): List<MyRegistration> =
        tx.execute { listMyRegistrations.listMyRegistrations(principal.name) } ?: emptyList()
}
