package ca.cairn.carhms.infrastructure.services

import ca.cairn.carhms.application.services.WeatherForecastService
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Component
import org.springframework.beans.factory.annotation.Value
import org.slf4j.LoggerFactory
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

@Component
class OpenMeteoAdapter(
    private val mapper: ObjectMapper,
    @Value("\${carhms.weather.force-failure:false}")
    private val forceFailure: Boolean
) : WeatherForecastService {

    private val log = LoggerFactory.getLogger(OpenMeteoAdapter::class.java)

    private val client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build()

    override fun forecastFor(trailName: String): String {

        if (forceFailure) {
            log.warn("Simulation : service météorologique indisponible")
            throw IllegalStateException("Service météo indisponible")
        }

        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=45.50&longitude=-75.85" +
            "&daily=temperature_2m_max,temperature_2m_min," +
            "precipitation_probability_max" +
            "&timezone=America%2FToronto&forecast_days=2"

        val request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofSeconds(8))
            .GET()
            .build()

        val response = client.send(
            request,
            HttpResponse.BodyHandlers.ofString()
        )

        check(response.statusCode() == 200) {
            "Service météo indisponible"
        }

        val daily = mapper.readTree(response.body()).path("daily")

        val maximum = daily.path("temperature_2m_max").path(1)
        val minimum = daily.path("temperature_2m_min").path(1)
        val rain = daily.path("precipitation_probability_max").path(1)

        check(maximum.isNumber && minimum.isNumber && rain.isNumber) {
            "Prévisions météorologiques incomplètes"
        }

        return "Température de ${minimum.asDouble()} à " +
            "${maximum.asDouble()} °C. " +
            "Probabilité de précipitations : ${rain.asInt()} %."
    }
}
