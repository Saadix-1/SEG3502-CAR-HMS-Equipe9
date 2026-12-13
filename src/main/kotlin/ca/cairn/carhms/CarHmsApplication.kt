package ca.cairn.carhms

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

/** Point d'entrée du backend CAR-HMS (livrable 3). */
@SpringBootApplication
@ConfigurationPropertiesScan
class CarHmsApplication

fun main(args: Array<String>) {
    runApplication<CarHmsApplication>(*args)
}
