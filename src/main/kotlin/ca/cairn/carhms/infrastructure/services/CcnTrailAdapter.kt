package ca.cairn.carhms.infrastructure.services

import ca.cairn.carhms.application.services.TrailAvailabilityService
import ca.cairn.carhms.domain.hikes.TrailInfo
import ca.cairn.carhms.domain.hikes.Difficulty
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component
import java.time.LocalDate

@Component
class CcnTrailAdapter : TrailAvailabilityService {

    private data class TrailRecord(
        val info: TrailInfo,
        val distanceKm: Double,
        val openingMonth: Int,
        val closingMonth: Int
    )

    private val trails: Map<String, TrailRecord> =
        ClassPathResource("ccn/trails.csv")
            .inputStream
            .bufferedReader(Charsets.UTF_8)
            .useLines { lines ->
                lines.drop(1)
                    .filter { it.isNotBlank() }
                    .map { line ->
                        val fields = line.split(";")

                        require(fields.size == 6) {
                            "Donnée CCN invalide : $line"
                        }

                        TrailRecord(
                            TrailInfo(
                                fields[0],
                                fields[1],
                                Difficulty.valueOf(fields[2])
                            ),
                            fields[3].toDouble(),
                            fields[4].toInt(),
                            fields[5].toInt()
                        )
                    }
                    .associateBy { it.info.trailId }
            }

    override fun findTrail(trailId: String): TrailInfo? =
        trails[trailId]?.info

    override fun isCcnAuthorized(trailId: String): Boolean =
        trails.containsKey(trailId)

    override fun isOpen(
        trailId: String,
        date: LocalDate
    ): Boolean {
        val trail = trails[trailId] ?: return false

        return date.monthValue in
            trail.openingMonth..trail.closingMonth
    }
}
