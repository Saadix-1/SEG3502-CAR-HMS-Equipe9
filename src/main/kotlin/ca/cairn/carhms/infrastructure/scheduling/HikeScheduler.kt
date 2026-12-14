package ca.cairn.carhms.infrastructure.scheduling

import ca.cairn.carhms.application.usecases.ProcessScheduledHikes
import org.springframework.stereotype.Component
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.transaction.support.TransactionTemplate

@Component
class HikeScheduler(
    private val process: ProcessScheduledHikes,
    private val tx: TransactionTemplate
) {

    @Scheduled(fixedDelay = 60000, initialDelay = 60000)
    @Synchronized
    fun run() {
        tx.executeWithoutResult {
            process.processScheduledHikes()
        }
    }
}
