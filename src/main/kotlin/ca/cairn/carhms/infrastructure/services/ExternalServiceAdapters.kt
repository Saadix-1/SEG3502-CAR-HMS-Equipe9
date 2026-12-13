package ca.cairn.carhms.infrastructure.services

import ca.cairn.carhms.application.services.EmailService
import ca.cairn.carhms.application.services.InvitationCodeService
import ca.cairn.carhms.infrastructure.config.CarHmsProperties
import org.slf4j.LoggerFactory
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component

/**
 * Adaptateur du service de courriel : SMTP (Mailpit dans Docker Compose).
 * En cas d'indisponibilité, l'exception remonte : les commandes l'interceptent (H6),
 * de sorte que la modification du domaine est conservée.
 */
@Component
class SmtpEmailService(
    private val mailSender: JavaMailSender,
    private val properties: CarHmsProperties
) : EmailService {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(to: String, subject: String, body: String) {
        val message = SimpleMailMessage()
        message.from = properties.mailFrom
        message.setTo(to)
        message.subject = subject
        message.text = body
        try {
            mailSender.send(message)
            log.info("Courriel envoyé à {} : {}", to, subject)
        } catch (exception: Exception) {
            log.warn("Service de courriel indisponible ({}) : courriel à {} non envoyé", exception.message, to)
            throw exception
        }
    }
}

/** Codes d'invitation émis par le club, configurés dans application.properties (H2). */
@Component
class ConfiguredInvitationCodeService(private val properties: CarHmsProperties) : InvitationCodeService {
    override fun isValid(code: String): Boolean =
        properties.invitationCodes.any { it.equals(code.trim(), ignoreCase = true) }
}
