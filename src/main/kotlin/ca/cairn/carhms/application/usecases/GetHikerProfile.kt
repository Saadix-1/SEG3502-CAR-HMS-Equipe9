package ca.cairn.carhms.application.usecases

data class HikerProfile(
    val email: String,
    val fullName: String,
    val phone: String,
    val address: String,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: String,
    val membershipStatus: String,
    val certificateNumber: String?,
    val certificateIssueDate: String?,
    val certificateExpiryDate: String?,
    val organizerLevel: String?
)

interface GetHikerProfile {
    fun getProfile(hikerEmail: String): HikerProfile
}
