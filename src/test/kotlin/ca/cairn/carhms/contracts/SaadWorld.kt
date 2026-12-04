package ca.cairn.carhms.contracts

import ca.cairn.carhms.application.dtos.queries.RegisterHikerQuery
import ca.cairn.carhms.application.usecases.implementation.BrowseHikesImpl
import ca.cairn.carhms.application.usecases.implementation.CancelSignUpImpl
import ca.cairn.carhms.application.usecases.implementation.RegisterHikerImpl
import ca.cairn.carhms.application.usecases.implementation.SignUpForHikeImpl
import ca.cairn.carhms.domain.hikers.HikerFacadeImpl
import ca.cairn.carhms.domain.hikes.Difficulty
import ca.cairn.carhms.domain.hikes.HikeFacadeImpl
import ca.cairn.carhms.domain.hikes.TrailInfo
import ca.cairn.carhms.domain.registrations.RegistrationFacadeImpl
import ca.cairn.carhms.stubs.InMemoryHikeRepository
import ca.cairn.carhms.stubs.InMemoryHikerRepository
import ca.cairn.carhms.stubs.InMemoryRegistrationRepository
import ca.cairn.carhms.stubs.MutableClock
import ca.cairn.carhms.stubs.RecordingDomainEventEmitter
import ca.cairn.carhms.stubs.StubEmailService
import ca.cairn.carhms.stubs.StubHikeFactory
import ca.cairn.carhms.stubs.StubHikerFactory
import ca.cairn.carhms.stubs.StubInvitationCodeService
import ca.cairn.carhms.stubs.StubPasswordEncoder
import ca.cairn.carhms.stubs.StubRegistrationFactory
import java.time.LocalDateTime

/**
 * Monde de test des contrats UC-01, UC-02, UC-05 et UC-06 : façades réelles du domaine
 * branchées sur les stubs (fabriques, dépôts, émetteur d'événements, services externes).
 */
class SaadWorld {
    val now: LocalDateTime = LocalDateTime.of(2026, 6, 1, 10, 0)
    val clock = MutableClock.at(now)
    val events = RecordingDomainEventEmitter()
    val emails = StubEmailService()
    val invitations = StubInvitationCodeService()

    val hikeRepository = InMemoryHikeRepository()
    val registrationRepository = InMemoryRegistrationRepository()
    val hikerRepository = InMemoryHikerRepository()

    val hikeFacade = HikeFacadeImpl(StubHikeFactory(clock), hikeRepository, events, clock)
    val registrationFacade = RegistrationFacadeImpl(StubRegistrationFactory(clock), registrationRepository, events, clock)
    val hikerFacade = HikerFacadeImpl(StubHikerFactory(), hikerRepository, events, clock)

    val browseHikes = BrowseHikesImpl(hikeFacade, registrationFacade, hikerFacade)
    val registerHiker = RegisterHikerImpl(invitations, StubPasswordEncoder(), hikerFacade)
    val signUpForHike = SignUpForHikeImpl(hikerFacade, hikeFacade, registrationFacade, emails)
    val cancelSignUp = CancelSignUpImpl(hikeFacade, registrationFacade, emails)

    /** Crée un randonneur actif directement par la façade (préparation des scénarios). */
    fun givenHiker(
        email: String,
        name: String = "Randonneur $email",
        skill: String = "intermédiaire",
        birthDate: String = "1995-04-12"
    ): String = hikerFacade.registerHiker(
        email, name, "613-555-0100", "1 rue Rideau, Ottawa", java.time.LocalDate.parse(birthDate),
        "Contact Urgence", "613-555-0199", skill, "hash", true, null
    )

    /** Crée une randonnée ouverte (départ dans 9 jours, date limite dans 7 jours par défaut). */
    fun givenHike(
        title: String,
        difficulty: Difficulty = Difficulty.MODERE,
        capacity: Int = 10,
        start: LocalDateTime = now.plusDays(9),
        organizerId: String = ORGANIZER,
        trailName: String = "Sentier Luskville"
    ): String = hikeFacade.createHike(
        organizerId, title, "Randonnée de groupe", TrailInfo("T-${trailName.hashCode()}", trailName, difficulty),
        start, 180, start.minusDays(2), capacity
    )

    fun validRegistrationQuery(email: String, birthDate: String, guardian: String?, code: String = VALID_CODE) =
        RegisterHikerQuery(
            invitationCode = code, email = email, password = "Secret123!", fullName = "Nouveau Membre",
            phone = "613-555-0111", address = "10 rue Elgin, Ottawa", birthDate = birthDate,
            emergencyContactName = "Parent", emergencyContactPhone = "613-555-0122",
            skillLevel = "débutant", waiverAccepted = true, guardianName = guardian
        )

    companion object {
        const val ORGANIZER = "olivia@cairn.ca"
        const val VALID_CODE = "INV-2026"
    }
}

/** Assertion simple, sans dépendance supplémentaire. */
fun expect(condition: Boolean, message: () -> String) {
    if (!condition) throw AssertionError(message())
}
