package ca.cairn.carhms.infrastructure.persistence.notifications

import ca.cairn.carhms.application.services.ReminderHistory
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component

@Entity
@Table(name = "sent_hike_reminders")
class SentHikeReminder(
    @Id
    var hikeId: String = ""
)

interface SentHikeReminderRepository :
    JpaRepository<SentHikeReminder, String>

@Component
class JpaReminderHistory(
    private val repository: SentHikeReminderRepository
) : ReminderHistory {

    override fun hasBeenSent(hikeId: String): Boolean =
        repository.existsById(hikeId)

    override fun markAsSent(hikeId: String) {
        repository.save(SentHikeReminder(hikeId))
    }
}
