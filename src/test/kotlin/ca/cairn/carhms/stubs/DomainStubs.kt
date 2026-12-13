package ca.cairn.carhms.stubs

import ca.cairn.carhms.domain.hikers.Hiker
import ca.cairn.carhms.domain.hikers.HikerFactory
import ca.cairn.carhms.domain.hikers.HikerRepository
import ca.cairn.carhms.domain.hikers.NewHikerData
import ca.cairn.carhms.domain.hikes.Capacity
import ca.cairn.carhms.domain.hikes.Hike
import ca.cairn.carhms.domain.hikes.HikeFactory
import ca.cairn.carhms.domain.hikes.HikeRepository
import ca.cairn.carhms.domain.hikes.HikeSchedule
import ca.cairn.carhms.domain.hikes.TrailInfo
import ca.cairn.carhms.domain.registrations.Registration
import ca.cairn.carhms.domain.registrations.RegistrationFactory
import ca.cairn.carhms.domain.registrations.RegistrationRepository
import ca.cairn.carhms.domain.registrations.RegistrationStatus
import ca.cairn.carhms.domain.registrations.WaitlistPosition
import java.time.Clock

// ---------- Randonnées ----------

class StubHikeFactory(private val clock: Clock) : HikeFactory {
    private var next = 1
    override fun createHike(
        organizerId: String, title: String, description: String,
        trail: TrailInfo, schedule: HikeSchedule, capacity: Capacity
    ): Hike = Hike("H-${next++}", organizerId, title, description, trail, schedule, capacity, clock.instant())
}

class InMemoryHikeRepository : HikeRepository {
    private val store = linkedMapOf<String, Hike>()
    override fun save(hike: Hike) {
        store[hike.id] = hike
    }
    override fun findById(hikeId: String): Hike? = store[hikeId]
    override fun findAll(): List<Hike> = store.values.toList()
}

// ---------- Inscriptions ----------

class StubRegistrationFactory(private val clock: Clock) : RegistrationFactory {
    private var next = 1
    override fun createConfirmed(hikeId: String, hikerId: String): Registration =
        Registration("R-${next++}", hikeId, hikerId, RegistrationStatus.CONFIRMEE, null, clock.instant())

    override fun createWaitlisted(hikeId: String, hikerId: String, position: WaitlistPosition): Registration =
        Registration("R-${next++}", hikeId, hikerId, RegistrationStatus.EN_ATTENTE, position, clock.instant())
}

class InMemoryRegistrationRepository : RegistrationRepository {
    private val store = linkedMapOf<String, Registration>()
    override fun save(registration: Registration) {
        store[registration.id] = registration
    }
    override fun findById(registrationId: String): Registration? = store[registrationId]
    override fun findByHike(hikeId: String): List<Registration> = store.values.filter { it.hikeId == hikeId }
    override fun findActive(hikeId: String, hikerId: String): Registration? =
        store.values.firstOrNull { it.hikeId == hikeId && it.hikerId == hikerId && it.isActive }
    override fun findByHiker(hikerId: String): List<Registration> = store.values.filter { it.hikerId == hikerId }
}

// ---------- Randonneurs ----------

class StubHikerFactory : HikerFactory {
    override fun createHiker(data: NewHikerData): Hiker = Hiker(
        data.email, data.fullName, data.phone, data.address, data.birthDate,
        data.emergencyContact, data.skillLevel, data.passwordHash, data.waiver
    )
}

class InMemoryHikerRepository : HikerRepository {
    private val store = linkedMapOf<String, Hiker>()
    override fun save(hiker: Hiker) {
        store[hiker.id] = hiker
    }
    override fun findById(hikerId: String): Hiker? = store[hikerId]
    fun count(): Int = store.size
}
