
package ca.cairn.carhms.contracts

import ca.cairn.carhms.application.dtos.queries.RegisterHikerQuery
import ca.cairn.carhms.application.services.CurrentActor
import ca.cairn.carhms.application.services.CurrentUserProvider
import ca.cairn.carhms.application.services.UserRole
import ca.cairn.carhms.application.usecases.implementation.BrowseHikesImpl
import ca.cairn.carhms.application.usecases.implementation.CancelSignUpImpl
import ca.cairn.carhms.application.usecases.implementation.RegisterHikerImpl
import ca.cairn.carhms.application.usecases.implementation.SignUpForHikeImpl
import ca.cairn.carhms.application.usecases.implementation.CancelHikeImpl
import ca.cairn.carhms.application.usecases.implementation.SendHikeReminderImpl
import ca.cairn.carhms.application.usecases.implementation.CloseHikeImpl
import ca.cairn.carhms.application.usecases.implementation.CreateHikeImpl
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
import ca.cairn.carhms.stubs.StubNotificationRetryQueue
import ca.cairn.carhms.stubs.StubReminderHistory
import ca.cairn.carhms.stubs.StubWeatherForecastService
import ca.cairn.carhms.stubs.StubTrailAvailabilityService
import java.time.LocalDateTime

class SaadWorld {

    val now: LocalDateTime = LocalDateTime.of(2026, 6, 1, 10, 0)
    val clock = MutableClock.at(now)
    val events = RecordingDomainEventEmitter()
    val emails = StubEmailService()
    val retryQueue = StubNotificationRetryQueue()
    val invitations = StubInvitationCodeService()

    val hikeRepository = InMemoryHikeRepository()
    val registrationRepository = InMemoryRegistrationRepository()
    val hikerRepository = InMemoryHikerRepository()

    val hikeFacade = HikeFacadeImpl(
        StubHikeFactory(clock), hikeRepository, events, clock
    )

    val registrationFacade = RegistrationFacadeImpl(
        StubRegistrationFactory(clock),
        registrationRepository,
        events,
        clock
    )

    val hikerFacade = HikerFacadeImpl(
        StubHikerFactory(), hikerRepository, events, clock
    )

    val browseHikes = BrowseHikesImpl(
        hikeFacade, registrationFacade, hikerFacade
    )

    val registerHiker = RegisterHikerImpl(
        invitations, StubPasswordEncoder(), hikerFacade
    )

    val signUpForHike = SignUpForHikeImpl(
        hikerFacade, hikeFacade, registrationFacade, emails
    )

    val cancelSignUp = CancelSignUpImpl(
        hikeFacade, registrationFacade, emails
    )

    val cancelHike = CancelHikeImpl(
        hikeFacade, registrationFacade, emails, retryQueue
    )

    val closeHike = CloseHikeImpl(hikeFacade)

    val weather = StubWeatherForecastService()
    val reminderHistory = StubReminderHistory()

    val sendHikeReminder = SendHikeReminderImpl(
        hikeFacade,
        registrationFacade,
        hikerFacade,
        emails,
        weather,
        reminderHistory
    )

    // UC-10 : création d'une randonnée

    val trails = StubTrailAvailabilityService()

    var currentActor = CurrentActor(
        ORGANIZER,
        UserRole.HIKER
    )

    val currentUserProvider = object : CurrentUserProvider {
        override fun currentActor(): CurrentActor {
            return this@SaadWorld.currentActor
        }
    }

    val createHike = CreateHikeImpl(
        hikeFacade,
        hikerFacade,
        trails,
        currentUserProvider
    )

    fun givenHiker(
        email: String,
        name: String = "Randonneur $email",
        skill: String = "intermédiaire",
        birthDate: String = "1995-04-12"
    ): String = hikerFacade.registerHiker(
        email, name, "613-555-0100", "1 rue Rideau, Ottawa",
        java.time.LocalDate.parse(birthDate),
        "Contact Urgence", "613-555-0199",
        skill, "hash", true, null
    )

    fun givenHike(
        title: String,
        difficulty: Difficulty = Difficulty.MODERE,
        capacity: Int = 10,
        start: LocalDateTime = now.plusDays(9),
        organizerId: String = ORGANIZER,
        trailName: String = "Sentier Luskville"
    ): String = hikeFacade.createHike(
        organizerId, title, "Randonnée de groupe",
        TrailInfo("T-${trailName.hashCode()}", trailName, difficulty),
        start, 180, start.minusDays(2), capacity
    )

    fun validRegistrationQuery(
        email: String,
        birthDate: String,
        guardian: String?,
        code: String = VALID_CODE
    ) = RegisterHikerQuery(
        invitationCode = code,
        email = email,
        password = "Secret123!",
        fullName = "Nouveau Membre",
        phone = "613-555-0111",
        address = "10 rue Elgin, Ottawa",
        birthDate = birthDate,
        emergencyContactName = "Parent",
        emergencyContactPhone = "613-555-0122",
        skillLevel = "débutant",
        waiverAccepted = true,
        guardianName = guardian
    )

    companion object {
        const val ORGANIZER = "olivia@cairn.ca"
        const val VALID_CODE = "INV-2026"
    }
}

fun expect(condition: Boolean, message: () -> String) {
    if (!condition) throw AssertionError(message())
}
