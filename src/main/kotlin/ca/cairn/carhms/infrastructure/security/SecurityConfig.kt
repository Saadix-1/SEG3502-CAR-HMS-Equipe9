package ca.cairn.carhms.infrastructure.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.ProviderManager
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextRepository

/**
 * Authentification par session (cookie HttpOnly, SameSite=Lax) et autorisation par rôle.
 * Seule la consultation des randonnées ouvertes (et l'enregistrement avec un code d'invitation)
 * est permise sans connexion.
 */
@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    fun securityFilterChain(http: HttpSecurity, contextRepository: SecurityContextRepository): SecurityFilterChain {
        http
            // API JSON consommée par le frontend servi sur la même origine; cookie SameSite=Lax (voir le document).
            .csrf { it.disable() }
            .securityContext { it.securityContextRepository(contextRepository) }
            .authorizeHttpRequests {
                it
                    // Visiteurs : connexion, consultation des randonnées ouvertes, enregistrement (UC-01, UC-02, UC-03)
                    .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/hikes").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/hikers").permitAll()
                    // Organisateurs certifiés : créer et annuler une randonnée (UC-10, UC-11)
                    .requestMatchers(HttpMethod.POST, "/api/hikes").hasRole(Roles.ORGANIZER)
                    .requestMatchers(HttpMethod.POST, "/api/hikes/*/cancellation").hasRole(Roles.ORGANIZER)
                    // Administrateurs : gestion des membres, rapport, déclenchements manuels (UC-07, UC-08, UC-09, UC-12)
                    .requestMatchers("/api/admin/**").hasRole(Roles.ADMIN)
                    // Tout le reste de l'API exige une connexion
                    .requestMatchers(HttpMethod.GET, "/api/me/organized-hikes").hasRole(Roles.ORGANIZER)
                .requestMatchers("/api/**").authenticated()
                    .anyRequest().permitAll()
            }
            .exceptionHandling { it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            // UC-04 : la déconnexion invalide la session et efface le cookie
            .logout {
                it.logoutUrl("/api/auth/logout")
                    .invalidateHttpSession(true)
                    .deleteCookies("JSESSIONID")
                    .logoutSuccessHandler(HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
            }
        return http.build()
    }

    @Bean
    fun securityContextRepository(): SecurityContextRepository = HttpSessionSecurityContextRepository()

    /** Les mots de passe sont hachés avec BCrypt (sel aléatoire, coût 10). */
    @Bean
    fun bcryptPasswordEncoder(): BCryptPasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun authenticationManager(userDetailsService: UserDetailsService, encoder: BCryptPasswordEncoder): AuthenticationManager {
        val provider = DaoAuthenticationProvider()
        provider.setUserDetailsService(userDetailsService)
        provider.setPasswordEncoder(encoder)
        return ProviderManager(provider)
    }
}

object Roles {
    const val HIKER = "HIKER"
    const val ORGANIZER = "ORGANIZER"
    const val ADMIN = "ADMIN"
}
