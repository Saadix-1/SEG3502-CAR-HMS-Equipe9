package ca.cairn.carhms.infrastructure.config

import org.springframework.boot.context.properties.ConfigurationProperties

/** Paramètres propres à CAR-HMS (application.properties, préfixe « carhms »). */
@ConfigurationProperties(prefix = "carhms")
data class CarHmsProperties(
    /** Codes d'invitation émis par le club (H2). */
    val invitationCodes: List<String> = emptyList(),
    /** Adresse d'expédition des courriels. */
    val mailFrom: String = "no-reply@cairn.ca",
    /** Crée les comptes et randonnées de démonstration au démarrage si la base est vide. */
    val seedDemoData: Boolean = true
)
