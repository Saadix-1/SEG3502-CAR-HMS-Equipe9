package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.dtos.queries.MyRegistration
import ca.cairn.carhms.application.usecases.ListMyRegistrations
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.registrations.RegistrationFacade
import java.time.Clock
import java.time.LocalDateTime

class ListMyRegistrationsImpl(
    private val registrationFacade: RegistrationFacade,
    private val hikeFacade: HikeFacade,
    private val clock: Clock
) : ListMyRegistrations {

    override fun listMyRegistrations(hikerEmail: String): List<MyRegistration> {
        val now = LocalDateTime.now(clock)
        return registrationFacade.activeRegistrationsOf(hikerEmail)
            .map { registration -> registration to hikeFacade.getHike(registration.hikeId) }
            .sortedBy { (_, hike) -> hike.schedule.start }
            .map { (registration, hike) ->
                MyRegistration(
                    hikeId = hike.id,
                    title = hike.title,
                    trailName = hike.trail.trailName,
                    startDateTime = hike.schedule.start.toString(),
                    registrationDeadline = hike.schedule.registrationDeadline.toString(),
                    status = registration.status.name,
                    waitlistPosition = registration.waitlistPosition?.rank,
                    cancellable = hike.isBeforeDeadline(now)
                )
            }
    }
}
