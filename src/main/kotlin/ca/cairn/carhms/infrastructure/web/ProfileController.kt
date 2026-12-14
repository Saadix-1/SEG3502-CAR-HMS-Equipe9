package ca.cairn.carhms.infrastructure.web

import ca.cairn.carhms.application.dtos.queries.UpdateHikerQuery
import ca.cairn.carhms.application.usecases.GetHikerProfile
import ca.cairn.carhms.application.usecases.HikerProfile
import ca.cairn.carhms.application.usecases.UpdateHiker
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.bind.annotation.*
import java.security.Principal

data class UpdateProfileRequest(
    val fullName: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val emergencyContactName: String? = null,
    val emergencyContactPhone: String? = null
)

@RestController
@RequestMapping("/api")
class ProfileController(
    private val getHikerProfile: GetHikerProfile,
    private val updateHiker: UpdateHiker,
    private val tx: TransactionTemplate
) {

    @GetMapping("/me/profile")
    fun myProfile(principal: Principal): HikerProfile =
        tx.execute {
            getHikerProfile.getProfile(principal.name)
        }!!

    @PutMapping("/me/profile")
    fun updateMyProfile(
        principal: Principal,
        @RequestBody body: UpdateProfileRequest
    ): HikerProfile = tx.execute {
        updateHiker.updateHiker(
            UpdateHikerQuery(
                hikerEmail = principal.name,
                fullName = body.fullName,
                phone = body.phone,
                address = body.address,
                emergencyContactName = body.emergencyContactName,
                emergencyContactPhone = body.emergencyContactPhone
            )
        )

        getHikerProfile.getProfile(principal.name)
    }!!

    @GetMapping("/admin/hikers/{email}")
    fun getMember(
        @PathVariable email: String
    ): HikerProfile = tx.execute {
        getHikerProfile.getProfile(email.trim().lowercase())
    }!!

    @PutMapping("/admin/hikers/{email}")
    fun updateMember(
        @PathVariable email: String,
        @RequestBody query: UpdateHikerQuery
    ): HikerProfile = tx.execute {
        val normalizedEmail = email.trim().lowercase()

        updateHiker.updateHiker(
            query.copy(hikerEmail = normalizedEmail)
        )

        getHikerProfile.getProfile(normalizedEmail)
    }!!
}
