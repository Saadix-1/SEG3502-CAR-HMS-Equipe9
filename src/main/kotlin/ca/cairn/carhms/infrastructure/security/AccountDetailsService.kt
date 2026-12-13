package ca.cairn.carhms.infrastructure.security

import ca.cairn.carhms.application.services.CurrentActor
import ca.cairn.carhms.application.services.CurrentUserProvider
import ca.cairn.carhms.application.services.PasswordEncoder
import ca.cairn.carhms.application.services.UserRole
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikers.MembershipStatus
import ca.cairn.carhms.infrastructure.persistence.hikers.HikerJpaEntity
import ca.cairn.carhms.infrastructure.persistence.hikers.SpringDataHikerRepository
import org.springframework.security.authentication.AnonymousAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.stereotype.Service
import java.time.Clock
import java.time.LocalDate

/**
 * Charge les comptes depuis la table des randonneurs.
 * Rôles : HIKER pour tout membre, ORGANIZER si le certificat de chef de randonnée est valide aujourd'hui,
 * ADMIN pour les administrateurs du club. Un membre dont l'adhésion est inactive ne peut pas se connecter.
 */
@Service
class AccountDetailsService(
    private val hikers: SpringDataHikerRepository,
    private val clock: Clock
) : UserDetailsService {

    override fun loadUserByUsername(username: String): UserDetails {
        val account = hikers.findById(username.trim().lowercase()).orElse(null)
            ?: hikers.findById(username.trim()).orElse(null)
            ?: throw UsernameNotFoundException("Compte introuvable")
        return User.withUsername(account.email)
            .password(account.passwordHash)
            .authorities(rolesOf(account, LocalDate.now(clock)).map { SimpleGrantedAuthority("ROLE_$it") })
            .disabled(account.membershipStatus != MembershipStatus.ACTIVE && !account.admin)
            .build()
    }

    companion object {
        fun rolesOf(account: HikerJpaEntity, today: LocalDate): List<String> {
            val roles = mutableListOf(Roles.HIKER)
            val issued = account.certificateIssueDate
            val expires = account.certificateExpiryDate
            if (account.certificateNumber != null && issued != null && expires != null &&
                !today.isBefore(issued) && !today.isAfter(expires)
            ) {
                roles += Roles.ORGANIZER
            }
            if (account.admin) roles += Roles.ADMIN
            return roles
        }
    }
}

/** Adaptateur du service applicatif PasswordEncoder (H4) : hachage BCrypt. */
@Component
class BCryptPasswordEncoderAdapter(private val bcrypt: BCryptPasswordEncoder) : PasswordEncoder {
    override fun encode(rawPassword: String): String {
        if (rawPassword.length < 8) throw DomainRuleViolation("Le mot de passe doit contenir au moins 8 caractères")
        return bcrypt.encode(rawPassword)
    }
}

/** Adaptateur du service applicatif CurrentUserProvider : lit l'utilisateur de la session Spring Security. */
@Component
class SpringSecurityCurrentUserProvider : CurrentUserProvider {
    override fun currentActor(): CurrentActor {
        val authentication = SecurityContextHolder.getContext().authentication
        if (authentication == null || !authentication.isAuthenticated || authentication is AnonymousAuthenticationToken) {
            throw DomainRuleViolation("Utilisateur non connecté")
        }
        val isAdmin = authentication.authorities.any { it.authority == "ROLE_${Roles.ADMIN}" }
        return CurrentActor(authentication.name, if (isAdmin) UserRole.ADMIN else UserRole.HIKER)
    }
}
