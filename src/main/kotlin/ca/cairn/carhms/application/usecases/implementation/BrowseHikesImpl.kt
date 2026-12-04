package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.dtos.queries.BrowseHikesQuery
import ca.cairn.carhms.application.dtos.queries.HikeSummary
import ca.cairn.carhms.application.usecases.BrowseHikes
import ca.cairn.carhms.domain.hikers.HikerFacade
import ca.cairn.carhms.domain.hikes.Difficulty
import ca.cairn.carhms.domain.hikes.HikeCriteria
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.registrations.RegistrationFacade
import java.time.LocalDate

/** UC-01 — Parcourir les randonnées (lecture seule : aucun événement émis). */
class BrowseHikesImpl(
    private val hikeFacade: HikeFacade,
    private val registrationFacade: RegistrationFacade,
    private val hikerFacade: HikerFacade
) : BrowseHikes {

    override fun browseHikes(query: BrowseHikesQuery): List<HikeSummary> {
        val criteria = HikeCriteria(
            trailName = query.trailName,
            date = query.date?.let { LocalDate.parse(it) },
            difficulty = query.difficulty?.let { Difficulty.fromLabel(it) }
        )
        val viewer = query.hikerEmail?.let { hikerFacade.findHiker(it) }

        return hikeFacade.findOpenHikes(criteria).map { hike ->
            val organizerName = hikerFacade.findHiker(hike.organizerId)?.fullName ?: hike.organizerId
            HikeSummary(
                hikeId = hike.id,
                title = hike.title,
                trailName = hike.trail.trailName,
                startDateTime = hike.schedule.start.toString(),
                difficulty = hike.difficulty.label,
                organizerName = organizerName,
                remainingPlaces = hike.capacity.max - registrationFacade.confirmedCount(hike.id),
                suitableForHiker = viewer?.let { hike.difficulty.rank <= it.skillLevel.rank }
            )
        }
    }
}
