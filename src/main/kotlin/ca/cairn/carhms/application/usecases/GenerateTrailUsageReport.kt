package ca.cairn.carhms.application.usecases

data class TrailUsageReportQuery(
    val trailId: String,
    val startDate: String,
    val endDate: String
)

data class TrailUsageReport(
    val trailId: String,
    val trailName: String,
    val startDate: String,
    val endDate: String,
    val totalHikes: Int,
    val totalParticipants: Int,
    val cancelledHikes: Int
)

interface GenerateTrailUsageReport {
    fun generateReport(
        query: TrailUsageReportQuery
    ): TrailUsageReport
}
