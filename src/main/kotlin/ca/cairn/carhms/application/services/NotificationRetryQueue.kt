package ca.cairn.carhms.application.services

data class PendingNotification(
    val recipient: String,
    val subject: String,
    val body: String
)

/** Conserve les notifications qui n'ont pas pu être envoyées. */
interface NotificationRetryQueue {
    fun enqueue(notification: PendingNotification)
}
