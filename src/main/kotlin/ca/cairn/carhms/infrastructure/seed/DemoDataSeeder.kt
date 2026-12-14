package ca.cairn.carhms.infrastructure.seed

import ca.cairn.carhms.application.services.PasswordEncoder
import ca.cairn.carhms.domain.hikers.HikerFacade
import ca.cairn.carhms.domain.hikers.OrganizerCertificate
import ca.cairn.carhms.domain.hikes.Difficulty
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.hikes.TrailInfo
import ca.cairn.carhms.domain.registrations.RegistrationFacade
import ca.cairn.carhms.infrastructure.config.CarHmsProperties
import ca.cairn.carhms.infrastructure.persistence.hikers.SpringDataHikerRepository
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * Données de démonstration (comptes de test du README et quelques randonnées),
 * créées par les façades du domaine si la base est vide.
 */
@Component
class DemoDataSeeder(
    private val properties: CarHmsProperties,
    private val hikerFacade: HikerFacade,
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val passwordEncoder: PasswordEncoder,
    private val hikerAccounts: SpringDataHikerRepository,
    private val clock: Clock,
    private val tx: TransactionTemplate
) : ApplicationRunner {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        if (!properties.seedDemoData) return

        tx.executeWithoutResult {
            if (hikerAccounts.count() == 0L) {
                seed()
            }

            seedSchedulerDemo()
        }
        log.info("Données de démonstration créées (voir README pour les comptes de test)")
    }

    private fun seed() {
        val today = LocalDate.now(clock)

        account(ADMIN, "Alice Admin", "Admin123!", "expert")
        hikerAccounts.findById(ADMIN).ifPresent { it.admin = true; hikerAccounts.save(it) }

        account(ORGANIZER, "Olivier Organisateur", "Organisateur123!", "expert")
        hikerFacade.updateHiker(
            ORGANIZER, null, null, null, null, null,
            OrganizerCertificate("CHR-2026-001", today.minusMonths(6), today.plusYears(2), "expert")
        )

        account(HIKER, "Rachel Randonneuse", "Randonneur123!", "intermédiaire")
        account(BEGINNER, "Bruno Débutant", "Debutant123!", "débutant")

        val base = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS).withHour(9)
        val pink = hike("Boucle du lac Pink", TrailInfo("LAC-PINK", "Sentier du Lac-Pink", Difficulty.FACILE), base.plusDays(5), 12)
        hike("Sentier King en automne", TrailInfo("KING", "Sentier King Mountain", Difficulty.MODERE), base.plusDays(8), 10)
        val wolf = hike("Défi des Loups", TrailInfo("WOLF", "Sentier des Loups", Difficulty.DIFFICILE), base.plusDays(11), 2)
        hike("Escarpement Luskville", TrailInfo("LUSKVILLE", "Sentier des chutes de Luskville", Difficulty.DIFFICILE), base.plusDays(13), 8)

        registrationFacade.signUp(pink, HIKER, 12)
        registrationFacade.signUp(wolf, ADMIN, 2)
    }


    private fun seedSchedulerDemo() {

        if (hikeFacade.findAllHikes().any {
                it.title == "DEMO - Rappel automatique"
            }) {
            return
        }

        val now = LocalDateTime.now(clock)

        val trail = TrailInfo(
            "LAC-PINK",
            "Sentier du Lac-Pink",
            Difficulty.FACILE
        )

        val tomorrow = now.toLocalDate()
            .plusDays(1)
            .atTime(10, 0)

        val reminder = hikeFacade.createHike(
            ORGANIZER,
            "DEMO - Rappel automatique",
            "Validation du rappel automatique UC-09.",
            trail,
            tomorrow,
            120,
            now.minusMinutes(10),
            10
        )

        registrationFacade.signUp(
            reminder, HIKER, 10
        )

        hikeFacade.createHike(
            ORGANIZER,
            "DEMO - Fermeture automatique",
            "Validation de la fermeture automatique UC-08.",
            trail,
            now.plusDays(3),
            120,
            now.minusMinutes(10),
            10
        )

        val cancelled = hikeFacade.createHike(
            ORGANIZER,
            "DEMO - Randonnée annulée",
            "Validation de l'absence de rappel.",
            trail,
            tomorrow,
            120,
            now.plusMinutes(10),
            10
        )

        registrationFacade.signUp(
            cancelled, HIKER, 10
        )

        hikeFacade.cancelHike(
            cancelled, ORGANIZER
        )

        log.info("Données de démonstration UC-08 et UC-09 créées")
    }

    private fun account(email: String, name: String, password: String, skill: String) {
        hikerFacade.registerHiker(
            email, name, "613-555-0100", "100 rue Laurier, Gatineau", LocalDate.of(1990, 5, 20),
            "Contact d'urgence", "613-555-0199", skill, passwordEncoder.encode(password), true, null
        )
    }

    private fun hike(title: String, trail: TrailInfo, start: LocalDateTime, capacity: Int): String =
        hikeFacade.createHike(
            ORGANIZER, title, "Randonnée de groupe organisée par le club Cairn.", trail,
            start, 180, start.minusDays(2), capacity
        )

    companion object {
        const val ADMIN = "admin@cairn.ca"
        const val ORGANIZER = "organisateur@cairn.ca"
        const val HIKER = "randonneur@cairn.ca"
        const val BEGINNER = "debutant@cairn.ca"
    }
}
