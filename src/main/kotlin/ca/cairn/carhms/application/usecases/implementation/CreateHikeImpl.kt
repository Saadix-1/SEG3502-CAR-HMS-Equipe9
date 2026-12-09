package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.usecases.CreateHike
import ca.cairn.carhms.application.dtos.queries.CreateHikeQuery
import ca.cairn.carhms.application.services.CurrentUserProvider
import ca.cairn.carhms.application.services.TrailAvailabilityService
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.hikers.HikerFacade
import ca.cairn.carhms.domain.hikers.SkillLevel
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

class CreateHikeImpl(
    private val hikeFacade: HikeFacade,
    private val hikerFacade: HikerFacade,
    private val trailService: TrailAvailabilityService,
    private val currentUserProvider: CurrentUserProvider
) : CreateHike {

    override fun createHike(query: CreateHikeQuery): String {
        val actor = currentUserProvider.currentActor()

        if (actor.id != query.organizerEmail) {
            throw DomainRuleViolation(
                "L'organisateur connecté ne correspond pas au compte demandé."
            )
        }

        val organizer = hikerFacade.getHiker(query.organizerEmail)

        val start = try {
            LocalDateTime.parse(query.startDateTime)
        } catch (e: DateTimeParseException) {
            throw DomainRuleViolation("La date de départ est invalide.")
        }

        val deadline = try {
            LocalDateTime.parse(query.registrationDeadline)
        } catch (e: DateTimeParseException) {
            throw DomainRuleViolation("La date limite d'inscription est invalide.")
        }

        val certificate = organizer.organizerCertificate
            ?: throw DomainRuleViolation(
                "L'organisateur ne possède pas de certificat."
            )

        if (!certificate.isValidOn(start.toLocalDate())) {
            throw DomainRuleViolation(
                "Le certificat de l'organisateur n'est pas valide à la date prévue."
            )
        }

        val trail = trailService.findTrail(query.trailId)
            ?: throw DomainRuleViolation("Le sentier demandé est introuvable.")

        if (!trailService.isCcnAuthorized(query.trailId)) {
            throw DomainRuleViolation("Ce sentier n'est pas autorisé par la CCN.")
        }

        if (!trailService.isOpen(query.trailId, start.toLocalDate())) {
            throw DomainRuleViolation("Le sentier est fermé à la date prévue.")
        }

        val organizerLevel = SkillLevel.fromLabel(certificate.organizerLevel)

        if (organizerLevel.rank < trail.difficulty.rank) {
            throw DomainRuleViolation(
                "Le niveau de l'organisateur est insuffisant pour ce sentier."
            )
        }

        if (deadline.isAfter(start) ||
            deadline.isBefore(start.minusDays(14))
        ) {
            throw DomainRuleViolation(
                "La date limite doit être comprise dans les 14 jours précédant le départ."
            )
        }

        if (query.title.isBlank() || query.description.isBlank()) {
            throw DomainRuleViolation(
                "Le titre et la description sont obligatoires."
            )
        }

        if (query.durationMinutes <= 0 || query.capacity <= 0) {
            throw DomainRuleViolation(
                "La durée et la capacité doivent être positives."
            )
        }

        return hikeFacade.createHike(
            organizerId = query.organizerEmail,
            title = query.title,
            description = query.description,
            trail = trail,
            start = start,
            durationMinutes = query.durationMinutes,
            registrationDeadline = deadline,
            capacity = query.capacity
        )
    }
}
