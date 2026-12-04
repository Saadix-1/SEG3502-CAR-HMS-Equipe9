package ca.cairn.carhms.domain.hikes

import java.time.LocalDate

/** Critères de recherche du catalogue (tous facultatifs). */
data class HikeCriteria(
    val trailName: String? = null,
    val date: LocalDate? = null,
    val difficulty: Difficulty? = null
)

/** Service de domaine : sélection et tri des randonnées ouvertes du catalogue (UC-01). */
class HikeCatalog {
    fun openHikes(hikes: List<Hike>, criteria: HikeCriteria): List<Hike> =
        hikes.asSequence()
            .filter { it.status == HikeStatus.OUVERTE }
            .filter { criteria.trailName == null || it.trail.trailName.equals(criteria.trailName, ignoreCase = true) }
            .filter { criteria.date == null || it.schedule.start.toLocalDate() == criteria.date }
            .filter { criteria.difficulty == null || it.difficulty == criteria.difficulty }
            .sortedBy { it.schedule.start }
            .toList()
}
