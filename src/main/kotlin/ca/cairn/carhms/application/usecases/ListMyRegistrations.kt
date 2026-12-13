package ca.cairn.carhms.application.usecases

import ca.cairn.carhms.application.dtos.queries.MyRegistration

/** Requête de lecture (livrable 3) : inscriptions actives du randonneur connecté, pour UC-06. */
interface ListMyRegistrations {
    fun listMyRegistrations(hikerEmail: String): List<MyRegistration>
}
