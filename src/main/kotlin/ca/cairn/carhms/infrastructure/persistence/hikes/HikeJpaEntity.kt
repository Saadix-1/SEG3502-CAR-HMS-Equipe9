package ca.cairn.carhms.infrastructure.persistence.hikes

import ca.cairn.carhms.domain.hikes.Difficulty
import ca.cairn.carhms.domain.hikes.HikeStatus
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Embeddable
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OrderColumn
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDateTime

/** Représentation persistante de l'agrégat Randonnée (modèle de données distinct du modèle du domaine). */
@Entity
@Table(name = "hikes")
class HikeJpaEntity(
    @Id
    var id: String = "",
    var organizerId: String = "",
    var title: String = "",
    @Column(length = 4000)
    var description: String = "",
    var trailId: String = "",
    var trailName: String = "",
    @Enumerated(EnumType.STRING)
    var difficulty: Difficulty = Difficulty.FACILE,
    var startDateTime: LocalDateTime = LocalDateTime.of(2000, 1, 1, 0, 0),
    var durationMinutes: Int = 0,
    var registrationDeadline: LocalDateTime = LocalDateTime.of(2000, 1, 1, 0, 0),
    var capacity: Int = 0,
    @Enumerated(EnumType.STRING)
    var status: HikeStatus = HikeStatus.OUVERTE,
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "hike_status_history", joinColumns = [JoinColumn(name = "hike_id")])
    @OrderColumn(name = "sort_order")
    var history: MutableList<StatusTransitionEmbeddable> = mutableListOf()
)

@Embeddable
class StatusTransitionEmbeddable(
    @Enumerated(EnumType.STRING)
    @Column(name = "from_status")
    var fromStatus: HikeStatus? = null,
    @Enumerated(EnumType.STRING)
    @Column(name = "to_status")
    var toStatus: HikeStatus = HikeStatus.OUVERTE,
    @Column(name = "changed_at")
    var changedAt: Instant = Instant.EPOCH,
    @Column(name = "changed_by")
    var changedBy: String = ""
)
