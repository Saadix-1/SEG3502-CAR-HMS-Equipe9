package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.dtos.queries.CloseHikeQuery
import ca.cairn.carhms.application.usecases.CloseHike
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.hikes.HikeStatus
import java.time.LocalDateTime

class CloseHikeImpl(
    private val hikeFacade: HikeFacade
) : CloseHike {

    override fun closeHike(query: CloseHikeQuery) {
        val hike = hikeFacade.getHike(query.hikeId)

        // Une randonnée annulée ou déjà fermée ne doit pas être modifiée.
        if (hike.status == HikeStatus.ANNULEE ||
            hike.status == HikeStatus.FERMEE
        ) {
            return
        }

        // Date à laquelle le système traite la fermeture.
        val processingDateTime = LocalDateTime.parse(query.closureDateTime)

        // La fermeture n'est due que lorsque la date limite est atteinte.
        if (processingDateTime.isBefore(hike.schedule.registrationDeadline)) {
            return
        }

        hikeFacade.closeHike(query.hikeId)
    }
}
