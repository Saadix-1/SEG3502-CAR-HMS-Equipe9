package ca.cairn.carhms.application.usecases.implementation

import ca.cairn.carhms.application.dtos.queries.CloseHikeQuery
import ca.cairn.carhms.application.dtos.queries.SendHikeReminderQuery
import ca.cairn.carhms.application.usecases.*
import ca.cairn.carhms.domain.hikes.HikeFacade
import ca.cairn.carhms.domain.hikes.HikeStatus
import java.time.Clock
import java.time.LocalDateTime

class ProcessScheduledHikesImpl(
    private val hikes: HikeFacade,
    private val closeHike: CloseHike,
    private val sendReminder: SendHikeReminder,
    private val clock: Clock
) : ProcessScheduledHikes {

    override fun processScheduledHikes() {
        val now = LocalDateTime.now(clock)

        hikes.findAllHikes()
            .filter { it.status != HikeStatus.ANNULEE }
            .forEach { hike ->

                closeHike.closeHike(
                    CloseHikeQuery(
                        hike.id,
                        now.toString()
                    )
                )

                sendReminder.sendHikeReminder(
                    SendHikeReminderQuery(
                        hike.id,
                        now.toString()
                    )
                )
            }
    }
}
