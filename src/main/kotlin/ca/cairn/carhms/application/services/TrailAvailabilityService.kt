package ca.cairn.carhms.application.services

import ca.cairn.carhms.domain.hikes.TrailInfo
import java.time.LocalDate

interface TrailAvailabilityService {
    fun findTrail(trailId: String): TrailInfo?
    fun isCcnAuthorized(trailId: String): Boolean
    fun isOpen(trailId: String, date: LocalDate): Boolean
}
