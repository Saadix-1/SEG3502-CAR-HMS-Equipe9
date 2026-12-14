package ca.cairn.carhms.infrastructure.web

import ca.cairn.carhms.application.dtos.queries.CreateHikeQuery
import ca.cairn.carhms.application.dtos.queries.CancelHikeQuery
import ca.cairn.carhms.application.usecases.*
import org.springframework.http.HttpStatus
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.bind.annotation.*
import java.security.Principal

data class CreateHikeRequest(
    val title: String,
    val description: String,
    val trailId: String,
    val startDateTime: String,
    val durationMinutes: Int,
    val registrationDeadline: String,
    val capacity: Int
)

data class CreateHikeResponse(
    val hikeId: String
)

data class CancelHikeRequest(
    val cancellationReason: String
)

@RestController
@RequestMapping("/api")
class OrganizerController(
    private val createHike: CreateHike,
    private val cancelHike: CancelHike,
    private val listOrganizedHikes: ListOrganizedHikes,
    private val tx: TransactionTemplate
) {

    @GetMapping("/me/organized-hikes")
    fun myHikes(): List<OrganizedHikeView> =
        tx.execute {
            listOrganizedHikes.listOrganizedHikes()
        } ?: emptyList()

    @PostMapping("/hikes")
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        principal: Principal,
        @RequestBody body: CreateHikeRequest
    ): CreateHikeResponse =
        tx.execute {
            val id = createHike.createHike(
                CreateHikeQuery(
                    organizerEmail = principal.name,
                    title = body.title,
                    description = body.description,
                    trailId = body.trailId,
                    startDateTime = body.startDateTime,
                    durationMinutes = body.durationMinutes,
                    registrationDeadline = body.registrationDeadline,
                    capacity = body.capacity
                )
            )

            CreateHikeResponse(id)
        }!!

    @PostMapping("/hikes/{hikeId}/cancellation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun cancel(
        principal: Principal,
        @PathVariable hikeId: String,
        @RequestBody body: CancelHikeRequest
    ) {
        tx.executeWithoutResult {
            cancelHike.cancelHike(
                CancelHikeQuery(
                    hikeId = hikeId,
                    organizerEmail = principal.name,
                    cancellationReason = body.cancellationReason
                )
            )
        }
    }
}
