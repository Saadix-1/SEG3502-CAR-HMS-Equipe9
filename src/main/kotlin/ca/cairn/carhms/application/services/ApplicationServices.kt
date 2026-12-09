package ca.cairn.carhms.application.services

/** Service de courriel externe (H6). */
interface EmailService {
    /** Envoie un courriel; lève une exception si le service est indisponible. */
    fun send(to: String, subject: String, body: String)
}

/** Validation des codes d'invitation émis hors du système (H2). */
interface InvitationCodeService {
    fun isValid(code: String): Boolean
}

/** Hachage sécurisé des mots de passe (H4). */
interface PasswordEncoder {
    fun encode(rawPassword: String): String
}

enum class UserRole {
    HIKER,
    ADMIN
}

data class CurrentActor(
    val id: String,
    val role: UserRole
)

interface CurrentUserProvider {
    fun currentActor(): CurrentActor
}
