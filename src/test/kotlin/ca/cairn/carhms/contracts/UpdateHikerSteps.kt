
package ca.cairn.carhms.contracts

import ca.cairn.carhms.application.dtos.queries.UpdateHikerQuery
import ca.cairn.carhms.application.services.CurrentActor
import ca.cairn.carhms.application.services.CurrentUserProvider
import ca.cairn.carhms.application.services.UserRole
import ca.cairn.carhms.application.usecases.implementation.UpdateHikerImpl
import ca.cairn.carhms.domain.common.DomainRuleViolation
import ca.cairn.carhms.domain.hikers.HikerContactUpdated
import ca.cairn.carhms.domain.hikers.HikerMembershipUpdated
import ca.cairn.carhms.domain.hikers.OrganizerApproved
import ca.cairn.carhms.domain.hikers.MembershipStatus
import io.cucumber.java.fr.Alors
import io.cucumber.java.fr.Etantdonné
import io.cucumber.java.fr.Quand

class UpdateHikerSteps {

    private val world = SaadWorld()

    private var actor = CurrentActor("membre@cairn.ca", UserRole.HIKER)

    private val currentUserProvider = object : CurrentUserProvider {
        override fun currentActor(): CurrentActor = actor
    }

    private val updateHiker = UpdateHikerImpl(
        world.hikerFacade,
        currentUserProvider
    )

    private val hikerEmail = "membre@cairn.ca"
    private var error: Exception? = null

    @Etantdonné("un randonneur est connecté")
    fun unRandonneurEstConnecte() {
        world.givenHiker(hikerEmail)
        actor = CurrentActor(hikerEmail, UserRole.HIKER)
    }

    @Quand("il soumet un nouveau numéro de téléphone valide")
    fun ilSoumetUnNouveauNumero() {
        updateHiker.updateHiker(
            UpdateHikerQuery(
                hikerEmail = hikerEmail,
                phone = "613-555-0200"
            )
        )
    }

    @Alors("ses coordonnées sont mises à jour")
    fun sesCoordonneesSontMisesAJour() {
        val hiker = world.hikerRepository.findById(hikerEmail)
        expect(hiker?.phone == "613-555-0200") {
            "Le numéro de téléphone n'a pas été mis à jour"
        }

        val events = world.events.ofType<HikerContactUpdated>()

        expect(events.size == 1) {
            "Un événement HikerContactUpdated est attendu"
        }

        expect(events.single().hikerId == hikerEmail) {
            "L'événement doit concerner le bon randonneur"
        }
    }

    @Etantdonné("un administrateur est connecté")
    fun unAdministrateurEstConnecte() {
        actor = CurrentActor("admin@cairn.ca", UserRole.ADMIN)
    }

    @Etantdonné("un randonneur existe")
    fun unRandonneurExiste() {
        world.givenHiker(hikerEmail)
    }

    @Quand("il enregistre un certificat avec numéro, dates et niveau d'organisateur valides")
    fun ilEnregistreUnCertificat() {
        updateHiker.updateHiker(
            UpdateHikerQuery(
                hikerEmail = hikerEmail,
                certificateNumber = "CERT-001",
                certificateIssueDate = "2026-01-01",
                certificateExpiryDate = "2027-01-01",
                organizerLevel = "intermédiaire"
            )
        )
    }

    @Alors("le randonneur devient organisateur de randonnée")
    fun leRandonneurDevientOrganisateur() {
        val hiker = world.hikerRepository.findById(hikerEmail)
        expect(hiker?.organizerCertificate?.number == "CERT-001") {
            "Le certificat de l'organisateur n'a pas été enregistré"
        }

        val events = world.events.ofType<OrganizerApproved>()

        expect(events.size == 1) {
            "Un événement OrganizerApproved est attendu"
        }

        expect(events.single().hikerId == hikerEmail) {
            "L'événement doit concerner le bon organisateur"
        }

        expect(events.single().certificateNumber == "CERT-001") {
            "Le numéro du certificat est incorrect"
        }
	expect(hiker?.organizerLevel == "intermédiaire") {
    		"Le niveau d'organisateur n'a pas été enregistré"
	}
    }

    @Etantdonné("un randonneur non administrateur est connecté")
    fun unRandonneurNonAdministrateurEstConnecte() {
        world.givenHiker(hikerEmail)
        actor = CurrentActor(hikerEmail, UserRole.HIKER)
    }

    @Quand("il tente de changer son statut d'adhésion")
    fun ilTenteDeChangerSonStatut() {
        try {
            updateHiker.updateHiker(
                UpdateHikerQuery(
                    hikerEmail = hikerEmail,
                    membershipStatus = "INACTIVE"
                )
            )
        } catch (e: DomainRuleViolation) {
            error = e
        }
    }

    @Alors("la modification est refusée")
    fun laModificationEstRefusee() {
        expect(error != null) {
            "La modification aurait dû être refusée"
        }

        val hiker = world.hikerRepository.findById(hikerEmail)
        expect(hiker?.membershipStatus?.name == "ACTIVE") {
            "Le statut d'adhésion ne devait pas changer"
        }

        expect(world.events.ofType<HikerMembershipUpdated>().isEmpty()) {
            "Aucun événement de modification ne doit être émis"
        }
    }

    @Quand("il désactive l'adhésion du randonneur")
    fun ilDesactiveAdhesion() {
        updateHiker.updateHiker(
            UpdateHikerQuery(
                hikerEmail = hikerEmail,
                membershipStatus = "INACTIVE"
            )
        )
    }

    @Alors("le statut d'adhésion est modifié et un événement est émis")
    fun adhesionModifieeEtEvenementEmis() {
        val hiker = world.hikerFacade.getHiker(hikerEmail)

        expect(hiker.membershipStatus == MembershipStatus.INACTIVE) {
            "Le statut d'adhésion doit être INACTIVE"
        }

        val events = world.events.ofType<HikerMembershipUpdated>()

        expect(events.size == 1) {
            "Un événement HikerMembershipUpdated est attendu"
        }

        expect(events.single().hikerId == hikerEmail) {
            "L'événement doit concerner le bon randonneur"
        }

        expect(events.single().status == MembershipStatus.INACTIVE) {
            "Le statut enregistré dans l'événement est incorrect"
        }
    }

}
