# language: fr
@priso @uc12
Fonctionnalité: Générer un rapport d'utilisation des sentiers

  Scénario: Générer un rapport avec plusieurs randonnées
    Etant donné que des randonnées et des inscriptions existent pour le rapport
    Quand l'administrateur génère le rapport du mois de juin
    Alors le rapport contient 3 randonnées, 3 participants et 1 annulation

  Scénario: Générer un rapport pour une période sans randonnée
    Etant donné que des randonnées et des inscriptions existent pour le rapport
    Quand l'administrateur génère le rapport du mois d'août
    Alors le rapport contient 0 randonnées, 0 participants et 0 annulation

  Scénario: Exclure les participants d'une randonnée annulée
    Etant donné que des randonnées et des inscriptions existent pour le rapport
    Quand l'administrateur génère le rapport du 12 juin
    Alors le rapport contient 1 randonnées, 0 participants et 1 annulation

  Scénario: Refuser une période invalide
    Etant donné que des randonnées et des inscriptions existent pour le rapport
    Quand l'administrateur demande un rapport avec une période invalide
    Alors la génération du rapport est refusée

  Scénario: Refuser un utilisateur non administrateur
    Etant donné que des randonnées et des inscriptions existent pour le rapport
    Quand un randonneur demande un rapport d'utilisation
    Alors la génération du rapport est refusée

  Scénario: Refuser un sentier inexistant
    Etant donné que des randonnées et des inscriptions existent pour le rapport
    Quand l'administrateur demande un rapport pour un sentier inexistant
    Alors la génération du rapport est refusée
