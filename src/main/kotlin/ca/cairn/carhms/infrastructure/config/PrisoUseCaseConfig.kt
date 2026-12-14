package ca.cairn.carhms.infrastructure.config

import ca.cairn.carhms.application.services.CurrentUserProvider
import ca.cairn.carhms.application.usecases.GetHikerProfile
import ca.cairn.carhms.application.usecases.UpdateHiker
import ca.cairn.carhms.application.usecases.implementation.GetHikerProfileImpl
import ca.cairn.carhms.application.usecases.implementation.UpdateHikerImpl
import ca.cairn.carhms.domain.hikers.HikerFacade
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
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
}
