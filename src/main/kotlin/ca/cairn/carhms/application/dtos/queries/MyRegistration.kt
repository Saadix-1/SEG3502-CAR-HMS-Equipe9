package ca.cairn.carhms.application.dtos.queries

/** Inscription active affichée dans « Mes inscriptions ». */
data class MyRegistration(
    val hikeId: String,
    val title: String,
    val trailName: String,
    val startDateTime: String,
    val registrationDeadline: String,
    val status: String,
    val waitlistPosition: Int?,
    val cancellable: Boolean
)
