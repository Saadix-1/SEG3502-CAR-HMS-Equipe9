package ca.cairn.carhms.infrastructure.services

import ca.cairn.carhms.application.services.TrailAvailabilityService
import ca.cairn.carhms.domain.hikes.TrailInfo
import ca.cairn.carhms.domain.hikes.Difficulty
import org.springframework.stereotype.Component
import java.time.LocalDate

@Component
class CcnTrailAdapter : TrailAvailabilityService {

    private val trails = listOf(
        TrailInfo("LAC-PINK", "Sentier du Lac-Pink", Difficulty.FACILE),
        TrailInfo("KING", "Sentier King Mountain", Difficulty.MODERE),
        TrailInfo("WOLF", "Sentier des Loups", Difficulty.DIFFICILE),
        TrailInfo("LUSKVILLE", "Sentier des chutes de Luskville", Difficulty.DIFFICILE)
    )

    override fun findTrail(trailId: String): TrailInfo? =
        trails.find { it.trailId == trailId }

    override fun isCcnAuthorized(trailId: String): Boolean =
        findTrail(trailId) != null

    override fun isOpen(trailId: String, date: LocalDate): Boolean {
        if (!isCcnAuthorized(trailId)) return false

        return date.monthValue in 5..10
    }
}
