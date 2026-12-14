package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.services.CurrentUserProvider
import ca.cairn.carhms.application.usecases.ListOrganizedHikes
import ca.cairn.carhms.application.usecases.OrganizedHikeView
import ca.cairn.carhms.domain.hikes.HikeFacade

class ListOrganizedHikesImpl(
    private val hikes: HikeFacade,
    private val currentUserProvider: CurrentUserProvider
) : ListOrganizedHikes {

    override fun listOrganizedHikes(): List<OrganizedHikeView> {
        val actor = currentUserProvider.currentActor()

        return hikes.findByOrganizer(actor.id).map { hike ->
            OrganizedHikeView(
                id = hike.id,
                title = hike.title,
                description = hike.description,
                trailName = hike.trail.trailName,
                startDateTime = hike.schedule.start.toString(),
                registrationDeadline =
                    hike.schedule.registrationDeadline.toString(),
                durationMinutes = hike.schedule.durationMinutes,
                status = hike.status.name
            )
        }
    }
}
