package ca.cairn.carhms.infrastructure.persistence.hikes

import ca.cairn.carhms.domain.hikes.Capacity
import ca.cairn.carhms.domain.hikes.Hike
import ca.cairn.carhms.domain.hikes.HikeFactory
import ca.cairn.carhms.domain.hikes.HikeRepository
import ca.cairn.carhms.domain.hikes.HikeSchedule
import ca.cairn.carhms.domain.hikes.StatusTransition
import ca.cairn.carhms.domain.hikes.TrailInfo
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component
import org.springframework.stereotype.Repository
import java.time.Clock
import java.util.UUID

@Repository
interface SpringDataHikeRepository : JpaRepository<HikeJpaEntity, String>

/** Adaptateur : implémente le dépôt du domaine avec JPA, en traduisant entre les deux modèles. */
@Component
class JpaHikeRepository(private val jpa: SpringDataHikeRepository) : HikeRepository {

    override fun save(hike: Hike) {
        val entity = jpa.findById(hike.id).orElseGet { HikeJpaEntity(id = hike.id) }
        entity.organizerId = hike.organizerId
        entity.title = hike.title
        entity.description = hike.description
        entity.trailId = hike.trail.trailId
        entity.trailName = hike.trail.trailName
        entity.difficulty = hike.trail.difficulty
        entity.startDateTime = hike.schedule.start
        entity.durationMinutes = hike.schedule.durationMinutes
        entity.registrationDeadline = hike.schedule.registrationDeadline
        entity.capacity = hike.capacity.max
        entity.status = hike.status
        entity.history.clear()
        entity.history.addAll(hike.history.map { StatusTransitionEmbeddable(it.from, it.to, it.at, it.by) })
        jpa.save(entity)
    }

    override fun findById(hikeId: String): Hike? = jpa.findById(hikeId).map { it.toDomain() }.orElse(null)

    override fun findAll(): List<Hike> = jpa.findAll().map { it.toDomain() }

    private fun HikeJpaEntity.toDomain(): Hike = Hike.restore(
        id = id,
        organizerId = organizerId,
        title = title,
        description = description,
        trail = TrailInfo(trailId, trailName, difficulty),
        schedule = HikeSchedule(startDateTime, durationMinutes, registrationDeadline),
        capacity = Capacity(capacity),
        history = history.map { StatusTransition(it.fromStatus, it.toStatus, it.changedAt, it.changedBy) }
    )
}

/** Fabrique : attribue un UUID aux nouvelles randonnées. */
@Component
class UuidHikeFactory(private val clock: Clock) : HikeFactory {
    override fun createHike(
        organizerId: String, title: String, description: String,
        trail: TrailInfo, schedule: HikeSchedule, capacity: Capacity
    ): Hike = Hike(UUID.randomUUID().toString(), organizerId, title, description, trail, schedule, capacity, clock.instant())
}
