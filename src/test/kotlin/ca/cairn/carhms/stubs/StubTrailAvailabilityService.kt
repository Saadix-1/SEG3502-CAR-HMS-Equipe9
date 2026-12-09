
package ca.cairn.carhms.stubs

import ca.cairn.carhms.application.services.TrailAvailabilityService
import ca.cairn.carhms.domain.hikes.TrailInfo
import java.time.LocalDate

class StubTrailAvailabilityService : TrailAvailabilityService {

    val trails = mutableMapOf<String, TrailInfo>()

    val closedDates = mutableSetOf<Pair<String, LocalDate>>()

    val unauthorizedTrails = mutableSetOf<String>()

    override fun findTrail(trailId: String): TrailInfo? {
        return trails[trailId]
    }

    override fun isCcnAuthorized(trailId: String): Boolean {
        return trails.containsKey(trailId) &&
            trailId !in unauthorizedTrails
    }

    override fun isOpen(trailId: String, date: LocalDate): Boolean {
        return trails.containsKey(trailId) &&
            (trailId to date) !in closedDates
    }
}
