package ca.cairn.carhms.infrastructure.web

import ca.cairn.carhms.application.usecases.GenerateTrailUsageReport
import ca.cairn.carhms.application.usecases.TrailUsageReport
import ca.cairn.carhms.application.usecases.TrailUsageReportQuery
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/admin/reports")
class ReportController(
    private val generateTrailUsageReport: GenerateTrailUsageReport,
    private val tx: TransactionTemplate
) {

    @GetMapping("/trail-usage")
    fun trailUsage(
        @RequestParam trailId: String,
        @RequestParam startDate: String,
        @RequestParam endDate: String
    ): TrailUsageReport =
        tx.execute {
            generateTrailUsageReport.generateReport(
                TrailUsageReportQuery(
                    trailId,
                    startDate,
                    endDate
                )
            )
        }!!
}
