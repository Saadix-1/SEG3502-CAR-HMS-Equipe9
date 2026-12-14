package ca.cairn.carhms.infrastructure.web

import ca.cairn.carhms.infrastructure.scheduling.HikeScheduler
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/admin/scheduler")
class SchedulerController(
    private val scheduler: HikeScheduler
) {

    @PostMapping("/run")
    fun run(): Map<String, String> {
        scheduler.run()

        return mapOf(
            "message" to "Traitements automatiques exécutés."
        )
    }
}
