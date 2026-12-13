package ca.cairn.carhms.infrastructure.web

import ca.cairn.carhms.domain.common.DomainRuleViolation
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.authentication.DisabledException
import org.springframework.security.core.AuthenticationException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.format.DateTimeParseException

data class ApiError(val message: String)

/** Traduit les erreurs en réponses HTTP lisibles par le frontend. */
@RestControllerAdvice
class ApiExceptionHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(DomainRuleViolation::class)
    fun ruleViolation(e: DomainRuleViolation) = ResponseEntity.badRequest().body(ApiError(e.message ?: "Requête refusée"))

    @ExceptionHandler(DateTimeParseException::class, HttpMessageNotReadableException::class, IllegalArgumentException::class)
    fun badInput(e: Exception) = ResponseEntity.badRequest().body(ApiError("Données invalides : ${e.message}"))

    @ExceptionHandler(DisabledException::class)
    fun disabled(e: DisabledException) =
        ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiError("Adhésion inactive : connexion refusée"))

    @ExceptionHandler(AuthenticationException::class)
    fun authentication(e: AuthenticationException) =
        ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiError("Courriel ou mot de passe invalide"))

    @ExceptionHandler(AccessDeniedException::class)
    fun accessDenied(e: AccessDeniedException) =
        ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiError("Accès refusé"))

    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException::class)
    fun notFound(e: Exception) = ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiError("Ressource introuvable"))

    @ExceptionHandler(Exception::class)
    fun unexpected(e: Exception): ResponseEntity<ApiError> {
        log.error("Erreur inattendue", e)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiError("Erreur interne du serveur"))
    }
}
