package ca.cairn.carhms.domain.registrations

/** Fabrique d'inscriptions : attribue un identifiant unique et l'horodatage. */
interface RegistrationFactory {
    fun createConfirmed(hikeId: String, hikerId: String): Registration
    fun createWaitlisted(hikeId: String, hikerId: String, position: WaitlistPosition): Registration
}

/** Dépôt des inscriptions. */
interface RegistrationRepository {
    fun save(registration: Registration)
    fun findById(registrationId: String): Registration?
    fun findByHike(hikeId: String): List<Registration>
    fun findActive(hikeId: String, hikerId: String): Registration?
    fun findByHiker(hikerId: String): List<Registration>
}
