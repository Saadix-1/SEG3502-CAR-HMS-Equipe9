
package ca.cairn.carhms.contracts

import ca.cairn.carhms.application.dtos.queries.CreateHikeQuery
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikers.OrganizerCertificate
import ca.cairn.carhms.domain.hikes.Difficulty
import ca.cairn.carhms.domain.hikes.HikeStatus
import ca.cairn.carhms.domain.hikes.TrailInfo
import io.cucumber.java.fr.Etantdonné
import io.cucumber.java.fr.Et
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Alors
import java.time.LocalDate

class CreateHikeSteps {

    private val world = SaadWorld()

    private val trailId = "CCN-001"
    private val start = world.now.plusDays(10)

    private var createdHikeId: String? = null
    private var error: DomainRuleViolation? = null

    private fun prepareOrganizer(expiryDate: LocalDate) {

        world.givenHiker(SaadWorld.ORGANIZER)

        val organizer = world.hikerFacade.getHiker(
            SaadWorld.ORGANIZER
        )

        organizer.approveOrganizer(
            OrganizerCertificate(
                "CERT-2026-001",
                LocalDate.of(2026, 1, 1),
                expiryDate,
                "intermédiaire"
            )
        )
    }

    private fun prepareTrail() {
        world.trails.trails[trailId] = TrailInfo(
            trailId,
            "Sentier Luskville",
            Difficulty.MODERE
        )
    }

    private fun submitHike() {

        val query = CreateHikeQuery(
            organizerEmail = SaadWorld.ORGANIZER,
            title = "Randonnée à Luskville",
            description = "Randonnée organisée en groupe",
            trailId = trailId,
            startDateTime = start.toString(),
            durationMinutes = 180,
            registrationDeadline = start.minusDays(7).toString(),
            capacity = 10
        )

        try {
            createdHikeId = world.createHike.createHike(query)
        } catch (e: DomainRuleViolation) {
            error = e
        }
    }

    @Etantdonné("un organisateur connecté possède un certificat valide à la date prévue")
    fun validOrganizer() {
        prepareOrganizer(LocalDate.of(2026, 12, 31))
    }

    @Et("son niveau permet de diriger la difficulté du sentier")
    fun sufficientOrganizerLevel() {
        val organizer = world.hikerFacade.getHiker(
            SaadWorld.ORGANIZER
        )

        expect(organizer.organizerCertificate != null) {
            "L'organisateur doit posséder un certificat."
        }
    }

    @Et("le sentier CCN autorise la randonnée et est ouvert à cette date")
    fun availableTrail() {
        prepareTrail()
    }

    @Quand("il soumet les informations complètes avec une date limite à moins de 14 jours du départ")
    fun submitValidHike() {
        submitHike()
    }

    @Alors("un identifiant unique est attribué à la randonnée")
    fun hikeIdentifierAssigned() {
        expect(error == null) {
            "La création a échoué : ${error?.message}"
        }

        expect(!createdHikeId.isNullOrBlank()) {
            "Aucun identifiant n'a été attribué."
        }

        val hike = world.hikeFacade.getHike(createdHikeId!!)

        expect(hike.id == createdHikeId) {
            "L'identifiant enregistré est incorrect."
        }
    }

    @Et("son statut initial est ouverte")
    fun initialStatusIsOpen() {
        val hike = world.hikeFacade.getHike(createdHikeId!!)

        expect(hike.status == HikeStatus.OUVERTE) {
            "Le statut initial doit être OUVERTE."
        }
    }

    @Etantdonné("le certificat de l'organisateur expire avant la date prévue")
    fun expiredCertificate() {
        prepareOrganizer(start.toLocalDate().minusDays(1))
        prepareTrail()
    }

    @Quand("il tente de créer une randonnée")
    fun submitWithExpiredCertificate() {
        submitHike()
    }

    @Alors("la création est refusée")
    fun creationRejected() {
        expect(error != null) {
            "La création aurait dû être refusée."
        }

        expect(createdHikeId == null) {
            "Aucune randonnée ne devait être créée."
        }
    }

    @Etantdonné("un sentier CCN est fermé à la date prévue")
    fun closedTrail() {
        prepareOrganizer(LocalDate.of(2026, 12, 31))
        prepareTrail()

        world.trails.closedDates.add(
            trailId to start.toLocalDate()
        )
    }

    @Quand("l'organisateur tente de créer une randonnée sur ce sentier")
    fun submitOnClosedTrail() {
        submitHike()
    }
}
