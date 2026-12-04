package ca.cairn.carhms.domain.hikes

/** Fabrique de randonnées : attribue un identifiant unique. Implémentation réelle au livrable 3. */
interface HikeFactory {
    fun createHike(
        organizerId: String,
        title: String,
        description: String,
        trail: TrailInfo,
        schedule: HikeSchedule,
        capacity: Capacity
    ): Hike
}

/** Dépôt des randonnées. Implémentation réelle au livrable 3. */
interface HikeRepository {
    fun save(hike: Hike)
    fun findById(hikeId: String): Hike?
    fun findAll(): List<Hike>
}
