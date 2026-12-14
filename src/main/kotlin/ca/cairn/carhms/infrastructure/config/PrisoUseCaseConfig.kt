package ca.cairn.carhms.infrastructure.config

import ca.cairn.carhms.application.services.*
import ca.cairn.carhms.application.usecases.*
import ca.cairn.carhms.application.usecases.implementation.*
import ca.cairn.carhms.domain.hikers.HikerFacade
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.registrations.RegistrationFacade
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling

@Configuration
@EnableScheduling
class PrisoUseCaseConfig {

    @Bean
    fun updateHiker(
        hikers: HikerFacade,
        currentUserProvider: CurrentUserProvider
    ): UpdateHiker =
        UpdateHikerImpl(hikers, currentUserProvider)

    @Bean
    fun getHikerProfile(
        hikers: HikerFacade,
        currentUserProvider: CurrentUserProvider
    ): GetHikerProfile =
        GetHikerProfileImpl(hikers, currentUserProvider)

    @Bean
    fun createHike(
        hikes: HikeFacade,
        hikers: HikerFacade,
        trails: TrailAvailabilityService,
        currentUserProvider: CurrentUserProvider
    ): CreateHike =
        CreateHikeImpl(
            hikes,
            hikers,
            trails,
            currentUserProvider
        )

    @Bean
    fun cancelHike(
        hikes: HikeFacade,
        registrations: RegistrationFacade,
        emailService: EmailService,
        retryQueue: NotificationRetryQueue
    ): CancelHike =
        CancelHikeImpl(
            hikes,
            registrations,
            emailService,
            retryQueue
        )

    @Bean
    fun listOrganizedHikes(
        hikes: HikeFacade,
        currentUserProvider: CurrentUserProvider
    ): ListOrganizedHikes =
        ListOrganizedHikesImpl(
            hikes,
            currentUserProvider
        )

    @Bean
    fun closeHike(
        hikes: HikeFacade
    ): CloseHike =
        CloseHikeImpl(hikes)

    @Bean
    fun sendHikeReminder(
        hikes: HikeFacade,
        registrations: RegistrationFacade,
        hikers: HikerFacade,
        email: EmailService,
        weather: WeatherForecastService,
        history: ReminderHistory
    ): SendHikeReminder =
        SendHikeReminderImpl(
            hikes,
            registrations,
            hikers,
            email,
            weather,
            history
        )

    @Bean
    fun processScheduledHikes(
        hikes: HikeFacade,
        closeHike: CloseHike,
        sendHikeReminder: SendHikeReminder,
        clock: java.time.Clock
    ): ProcessScheduledHikes =
        ProcessScheduledHikesImpl(
            hikes,
            closeHike,
            sendHikeReminder,
            clock
        )

    @Bean
    fun generateTrailUsageReport(
        hikes: HikeFacade,
        registrations: RegistrationFacade,
        trails: TrailAvailabilityService,
        currentUserProvider: CurrentUserProvider
    ): GenerateTrailUsageReport =
        GenerateTrailUsageReportImpl(
            hikes,
            registrations,
            trails,
            currentUserProvider
        )
}
