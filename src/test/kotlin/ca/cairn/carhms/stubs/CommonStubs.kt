package ca.cairn.carhms.stubs

import ca.cairn.carhms.application.services.EmailService
import ca.cairn.carhms.application.services.InvitationCodeService
import ca.cairn.carhms.application.services.PasswordEncoder
import ca.cairn.carhms.domain.common.DomainEvent
import ca.cairn.carhms.domain.common.DomainEventEmitter
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import ca.cairn.carhms.application.services.NotificationRetryQueue
import ca.cairn.carhms.application.services.PendingNotification
import ca.cairn.carhms.application.services.ReminderHistory
import ca.cairn.carhms.application.services.WeatherForecastService

/** Horloge modifiable pour simuler le passage du temps (date limite, etc.). */
class MutableClock(private var current: Instant, private val zone: ZoneId = ZoneOffset.UTC) : Clock() {
    override fun getZone(): ZoneId = zone
    override fun withZone(zone: ZoneId): Clock = MutableClock(current, zone)
    override fun instant(): Instant = current
    fun setTo(dateTime: LocalDateTime) {
        current = dateTime.toInstant(ZoneOffset.UTC)
    }

    companion object {
        fun at(dateTime: LocalDateTime) = MutableClock(dateTime.toInstant(ZoneOffset.UTC))
    }
}

/** Stub de l'émetteur : conserve les événements émis pour les vérifier dans les contrats. */
class RecordingDomainEventEmitter : DomainEventEmitter {
    val events = mutableListOf<DomainEvent>()
    override fun emit(event: DomainEvent) {
        events += event
    }

    inline fun <reified T : DomainEvent> ofType(): List<T> = events.filterIsInstance<T>()
}

data class SentEmail(val to: String, val subject: String, val body: String)

/** Stub du service de courriel; peut simuler une panne. */
class StubEmailService : EmailService {
    val sent = mutableListOf<SentEmail>()
    var available = true
    override fun send(to: String, subject: String, body: String) {
        if (!available) throw IllegalStateException("Service de messagerie indisponible")
        sent += SentEmail(to, subject, body)
    }
}

class StubInvitationCodeService(vararg codes: String) : InvitationCodeService {
    val validCodes = codes.toMutableSet()
    override fun isValid(code: String): Boolean = code in validCodes
}

class StubPasswordEncoder : PasswordEncoder {
    override fun encode(rawPassword: String): String = "hash:" + rawPassword.reversed()
}
/** File d'attente de test pour les notifications à renvoyer. */
class StubNotificationRetryQueue : NotificationRetryQueue {
    val pending = mutableListOf<PendingNotification>()

    override fun enqueue(notification: PendingNotification) {
        pending.add(notification)
    }
}
class StubWeatherForecastService : WeatherForecastService {
    var available = true

    override fun forecastFor(trailName: String): String {
        if (!available) {
            throw IllegalStateException("Service météorologique indisponible")
        }

        return "Ensoleillé, température de 18 degrés"
    }
}

class StubReminderHistory : ReminderHistory {
    private val sentReminders = mutableSetOf<String>()

    override fun hasBeenSent(hikeId: String): Boolean =
        hikeId in sentReminders

    override fun markAsSent(hikeId: String) {
        sentReminders.add(hikeId)
    }
}
