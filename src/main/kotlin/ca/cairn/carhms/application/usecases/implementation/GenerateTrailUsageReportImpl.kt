package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.services.CurrentUserProvider
import ca.cairn.carhms.application.services.UserRole
import ca.cairn.carhms.application.services.TrailAvailabilityService
import ca.cairn.carhms.application.usecases.*
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.hikes.HikeStatus
import ca.cairn.carhms.domain.registrations.RegistrationFacade
import java.time.LocalDate

class GenerateTrailUsageReportImpl(
    private val hikes: HikeFacade,
    private val registrations: RegistrationFacade,
    private val trails: TrailAvailabilityService,
    private val currentUserProvider: CurrentUserProvider
) : GenerateTrailUsageReport {

    override fun generateReport(
        query: TrailUsageReportQuery
    ): TrailUsageReport {

        val actor = currentUserProvider.currentActor()

        if (actor.role != UserRole.ADMIN) {
            throw DomainRuleViolation(
                "Seul un administrateur peut générer un rapport"
            )
        }

        val start = LocalDate.parse(query.startDate)
        val end = LocalDate.parse(query.endDate)

        if (end.isBefore(start)) {
            throw DomainRuleViolation(
                "La date de fin doit être postérieure ou égale à la date de début"
            )
        }

        val trail = trails.findTrail(query.trailId)
            ?: throw DomainRuleViolation("Sentier introuvable")

        val selectedHikes = hikes.findAllHikes()
            .filter { hike ->
                val date = hike.schedule.start.toLocalDate()

                hike.trail.trailId == query.trailId &&
                    !date.isBefore(start) &&
                    !date.isAfter(end)
            }

        val cancelled = selectedHikes.count {
            it.status == HikeStatus.ANNULEE
        }

        val participants = selectedHikes
            .filter { it.status != HikeStatus.ANNULEE }
            .sumOf {
                registrations.confirmedCount(it.id)
            }

        return TrailUsageReport(
            trailId = trail.trailId,
            trailName = trail.trailName,
            startDate = start.toString(),
            endDate = end.toString(),
            totalHikes = selectedHikes.size,
            totalParticipants = participants,
            cancelledHikes = cancelled
        )
    }
}
