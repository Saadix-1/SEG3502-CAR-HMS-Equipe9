package ca.cairn.carhms.application.services

/**
 * Fournit les prévisions météorologiques pour un sentier.
 * Une exception signifie que les prévisions sont indisponibles.
 */
interface WeatherForecastService {
    fun forecastFor(trailName: String): String
}

/**
 * Permet de vérifier et d'enregistrer les rappels déjà envoyés.
 */
interface ReminderHistory {
    fun hasBeenSent(hikeId: String): Boolean
    fun markAsSent(hikeId: String)
}
