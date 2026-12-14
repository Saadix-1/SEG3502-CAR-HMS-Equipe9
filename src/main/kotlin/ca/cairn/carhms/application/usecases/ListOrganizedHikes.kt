package ca.cairn.carhms.application.usecases

data class OrganizedHikeView(
    val id: String,
    val title: String,
    val description: String,
    val trailName: String,
    val startDateTime: String,
    val registrationDeadline: String,
    val durationMinutes: Int,
    val status: String
)

interface ListOrganizedHikes {
    fun listOrganizedHikes(): List<OrganizedHikeView>
}
