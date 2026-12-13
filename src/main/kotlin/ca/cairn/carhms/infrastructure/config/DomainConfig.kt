package ca.cairn.carhms.infrastructure.config

import ca.cairn.carhms.application.services.EmailService
import ca.cairn.carhms.application.services.InvitationCodeService
import ca.cairn.carhms.application.services.PasswordEncoder
import ca.cairn.carhms.application.usecases.BrowseHikes
import ca.cairn.carhms.application.usecases.CancelSignUp
import ca.cairn.carhms.application.usecases.ListMyRegistrations
import ca.cairn.carhms.application.usecases.RegisterHiker
import ca.cairn.carhms.application.usecases.SignUpForHike
import ca.cairn.carhms.application.usecases.implementation.BrowseHikesImpl
import ca.cairn.carhms.application.usecases.implementation.CancelSignUpImpl
import ca.cairn.carhms.application.usecases.implementation.ListMyRegistrationsImpl
import ca.cairn.carhms.application.usecases.implementation.RegisterHikerImpl
import ca.cairn.carhms.application.usecases.implementation.SignUpForHikeImpl
import ca.cairn.carhms.domain.common.DomainEventEmitter
import ca.cairn.carhms.domain.hikers.HikerFacade
import ca.cairn.carhms.domain.hikers.HikerFacadeImpl
import ca.cairn.carhms.domain.hikers.HikerFactory
import ca.cairn.carhms.domain.hikers.HikerRepository
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.hikes.HikeFacadeImpl
import ca.cairn.carhms.domain.hikes.HikeFactory
import ca.cairn.carhms.domain.hikes.HikeRepository
import ca.cairn.carhms.domain.registrations.RegistrationFacade
import ca.cairn.carhms.domain.registrations.RegistrationFacadeImpl
import ca.cairn.carhms.domain.registrations.RegistrationFactory
import ca.cairn.carhms.domain.registrations.RegistrationRepository
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

/**
 * Racine de composition : les couches domaine et application ne connaissent pas Spring.
 * Les façades et les commandes sont construites ici, et leurs dépendances (dépôts, fabriques,
 * services extérieurs) sont injectées depuis l'infrastructure (inversion des dépendances).
 *
 * Les commandes de Priso (UC-07 à UC-12) sont déclarées dans PrisoUseCaseConfig.
 */
@Configuration
class DomainConfig {

    @Bean
    fun clock(): Clock = Clock.systemDefaultZone()

    // ---------- Façades du domaine ----------

    @Bean
    fun hikeFacade(factory: HikeFactory, repository: HikeRepository, emitter: DomainEventEmitter, clock: Clock): HikeFacade =
        HikeFacadeImpl(factory, repository, emitter, clock)

    @Bean
    fun registrationFacade(
        factory: RegistrationFactory, repository: RegistrationRepository, emitter: DomainEventEmitter, clock: Clock
    ): RegistrationFacade = RegistrationFacadeImpl(factory, repository, emitter, clock)

    @Bean
    fun hikerFacade(factory: HikerFactory, repository: HikerRepository, emitter: DomainEventEmitter, clock: Clock): HikerFacade =
        HikerFacadeImpl(factory, repository, emitter, clock)

    // ---------- Commandes UC-01, UC-02, UC-05, UC-06 ----------

    @Bean
    fun browseHikes(hikes: HikeFacade, registrations: RegistrationFacade, hikers: HikerFacade): BrowseHikes =
        BrowseHikesImpl(hikes, registrations, hikers)

    @Bean
    fun registerHiker(invitations: InvitationCodeService, passwordEncoder: PasswordEncoder, hikers: HikerFacade): RegisterHiker =
        RegisterHikerImpl(invitations, passwordEncoder, hikers)

    @Bean
    fun signUpForHike(hikers: HikerFacade, hikes: HikeFacade, registrations: RegistrationFacade, email: EmailService): SignUpForHike =
        SignUpForHikeImpl(hikers, hikes, registrations, email)

    @Bean
    fun cancelSignUp(hikes: HikeFacade, registrations: RegistrationFacade, email: EmailService): CancelSignUp =
        CancelSignUpImpl(hikes, registrations, email)

    @Bean
    fun listMyRegistrations(registrations: RegistrationFacade, hikes: HikeFacade, clock: Clock): ListMyRegistrations =
        ListMyRegistrationsImpl(registrations, hikes, clock)
}
