package ca.cairn.carhms.infrastructure.services

import ca.cairn.carhms.application.services.EmailService
import ca.cairn.carhms.application.services.NotificationRetryQueue
import ca.cairn.carhms.application.services.PendingNotification
import org.springframework.stereotype.Component
import org.springframework.scheduling.annotation.Scheduled
import java.util.concurrent.ConcurrentLinkedQueue

@Component
class EmailRetryQueue(
    private val emailService: EmailService
) : NotificationRetryQueue {

    private val pending =
        ConcurrentLinkedQueue<PendingNotification>()

    override fun enqueue(notification: PendingNotification) {
        pending.add(notification)
    }

    @Scheduled(fixedDelay = 60000)
    fun retryNotifications() {
        val count = pending.size

        repeat(count) {
            val notification = pending.poll()

            if (notification != null) {
                try {
                    emailService.send(
                        notification.recipient,
                        notification.subject,
                        notification.body
                    )
                } catch (exception: Exception) {
                    pending.add(notification)
                }
            }
        }
    }
}
