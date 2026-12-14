package ca.cairn.carhms.contracts

import ca.cairn.carhms.application.services.CurrentActor
import ca.cairn.carhms.application.services.UserRole
import ca.cairn.carhms.application.usecases.TrailUsageReport
import ca.cairn.carhms.application.usecases.TrailUsageReportQuery
import ca.cairn.carhms.application.usecases.implementation.GenerateTrailUsageReportImpl
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikes.Difficulty
import ca.cairn.carhms.domain.hikes.TrailInfo
import ca.cairn.carhms.stubs.StubRegistrationFactory
import io.cucumber.java.fr.Etantdonnéque
import io.cucumber.java.fr.Quand
import io.cucumber.java.fr.Alors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue

class GenerateTrailUsageReportSteps {

    private val world = SaadWorld()

    private val service = GenerateTrailUsageReportImpl(
        world.hikeFacade,
        world.registrationFacade,
        world.trails,
        world.currentUserProvider
    )

    private val registrationFactory =
        StubRegistrationFactory(world.clock)

    private val trailId = "LAC-PINK"

    private var report: TrailUsageReport? = null
    private var refused = false

    private fun createHike(
        title: String,
        day: Long,
        trail: TrailInfo
    ): String {

        val start = world.now.plusDays(day)

        return world.hikeFacade.createHike(
            SaadWorld.ORGANIZER,
            title,
            "Randonnée pour le rapport",
            trail,
            start,
            120,
            start.minusDays(2),
            10
        )
    }

    private fun register(
        hikeId: String,
        email: String
    ) {
        world.registrationRepository.save(
            registrationFactory.createConfirmed(
                hikeId,
                email
            )
        )
    }

    private fun generate(
        startDate: String,
        endDate: String,
        selectedTrail: String = trailId
    ) {
        report = null
        refused = false

        try {
            report = service.generateReport(
                TrailUsageReportQuery(
                    selectedTrail,
                    startDate,
                    endDate
                )
            )
        } catch (exception: DomainRuleViolation) {
            refused = true
        }
    }

    @Etantdonnéque(
        "des randonnées et des inscriptions existent pour le rapport"
    )
    fun prepareData() {

        world.currentActor = CurrentActor(
            "admin@cairn.ca",
            UserRole.ADMIN
        )

        val trail = TrailInfo(
            trailId,
            "Sentier du Lac-Pink",
            Difficulty.FACILE
        )

        val otherTrail = TrailInfo(
            "KING",
            "Sentier King Mountain",
            Difficulty.MODERE
        )

        world.trails.trails[trailId] = trail
        world.trails.trails["KING"] = otherTrail

        val first = createHike(
            "Première randonnée", 9, trail
        )

        val second = createHike(
            "Deuxième randonnée", 10, trail
        )

        val cancelled = createHike(
            "Randonnée annulée", 11, trail
        )

        val outsidePeriod = createHike(
            "Randonnée de juillet", 40, trail
        )

        val differentTrail = createHike(
            "Randonnée sur un autre sentier",
            9,
            otherTrail
        )

        val alice = world.givenHiker("alice@cairn.ca")
        val bob = world.givenHiker("bob@cairn.ca")
        val charlie = world.givenHiker("charlie@cairn.ca")

        register(first, alice)
        register(first, bob)
        register(second, charlie)

        register(cancelled, alice)
        register(outsidePeriod, bob)
        register(differentTrail, charlie)

        world.hikeFacade.cancelHike(
            cancelled,
            SaadWorld.ORGANIZER
        )
    }

    @Quand(
        "l'administrateur génère le rapport du mois de juin"
    )
    fun juneReport() {
        generate("2026-06-01", "2026-06-30")
    }

    @Quand(
        "l'administrateur génère le rapport du mois d'août"
    )
    fun augustReport() {
        generate("2026-08-01", "2026-08-31")
    }

    @Quand(
        "l'administrateur génère le rapport du 12 juin"
    )
    fun cancelledHikeReport() {
        generate("2026-06-12", "2026-06-12")
    }

    @Quand(
        "l'administrateur demande un rapport avec une période invalide"
    )
    fun invalidPeriod() {
        generate("2026-06-30", "2026-06-01")
    }

    @Quand(
        "un randonneur demande un rapport d'utilisation"
    )
    fun unauthorizedUser() {

        world.currentActor = CurrentActor(
            "alice@cairn.ca",
            UserRole.HIKER
        )

        generate("2026-06-01", "2026-06-30")
    }

    @Quand(
        "l'administrateur demande un rapport pour un sentier inexistant"
    )
    fun unknownTrail() {
        generate(
            "2026-06-01",
            "2026-06-30",
            "INEXISTANT"
        )
    }

    @Alors(
        "le rapport contient {int} randonnées, {int} participants et {int} annulation"
    )
    fun verifyReport(
        hikes: Int,
        participants: Int,
        cancellations: Int
    ) {

        val result = requireNotNull(report)

        assertEquals(hikes, result.totalHikes)
        assertEquals(participants, result.totalParticipants)
        assertEquals(cancellations, result.cancelledHikes)
    }

    @Alors("la génération du rapport est refusée")
    fun verifyRefusal() {
        assertTrue(refused)
        assertEquals(null, report)
    }
}
