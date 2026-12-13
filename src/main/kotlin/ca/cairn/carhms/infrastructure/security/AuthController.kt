package ca.cairn.carhms.infrastructure.security

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

data class LoginRequest(val email: String, val password: String)

data class AccountView(val email: String, val roles: List<String>)

/**
 * UC-03 Se connecter : authentifie et ouvre une session. UC-04 Se déconnecter : POST /api/auth/logout,
 * traité par le filtre de déconnexion de Spring Security (voir SecurityConfig).
 */
@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authenticationManager: AuthenticationManager,
    private val contextRepository: SecurityContextRepository
) {

    @PostMapping("/login")
    fun login(@RequestBody body: LoginRequest, request: HttpServletRequest, response: HttpServletResponse): AccountView {
        val authentication = authenticationManager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(body.email.trim(), body.password)
        )
        // Nouvelle session après authentification (protection contre la fixation de session).
        request.getSession(true)
        request.changeSessionId()
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = authentication
        SecurityContextHolder.setContext(context)
        contextRepository.saveContext(context, request, response)
        return view(authentication)
    }

    /** Compte de la session courante (401 si aucune session). */
    @GetMapping("/me")
    fun me(authentication: Authentication): AccountView = view(authentication)

    private fun view(authentication: Authentication) = AccountView(
        email = authentication.name,
        roles = authentication.authorities.mapNotNull { it.authority?.removePrefix("ROLE_") }
    )
}
