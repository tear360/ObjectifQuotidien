# Changelog

## v2.0.1
- Nouvelle icône d'application : check rond blanc sur fond bleu, plus propre

## v2.0.0
- Refonte complète de l'interface en thème sombre (Material 3, fond noir, accents bleus)
- Onglet « Aujourd'hui » : carte résumé bleu foncé avec anneau de progression, date, compteur, liste des tâches à cocher
- Onglet « Tâches » : gestion des tâches (ajouter/modifier/supprimer) avec bouton +
- Onglet « Stats » : jours de suite, record, tâches faites, taux 30 jours, barres 14 jours, stats par tâche
- Données de démonstration au premier lancement pour visualiser l'interface

## v1.2.1
- Correction du crash au démarrage de la v1.1.0 (`ClassCastException` sur le bouton d'ajout)
- Correction d'un crash potentiel dans l'onglet Stats lors du premier lancement (historique vide)
- Tests complets sur émulateur : ajout/cochage d'objectif, navigation entre les 3 onglets

## v1.2.0
- Correction de l'auto-mise à jour : vérification à **chaque lancement** (plus de blocage de 6 h après une premiere ouverture)
- Meilleur retour en cas d'erreur réseau lors d'une vérification manuelle
- Liste des objectifs simplifiée (bouton « Ajouter un objectif » toujours visible, style « fait » barré)

## v1.1.0
- Refonte complète de l'interface (thème bleu/blanc, plus lisible)
- Navigation en bas avec 3 onglets : Objectifs, Stats, Réglages
- Sections plus claires (progression du jour, vue d'ensemble, historique, mises à jour)
- Écran Réglages dédié (version, dépôt, vérification manuelle des mises à jour)

## v1.0.0
- Première version
- Onglet « Aujourd'hui » : liste d'objectifs quotidiens à cocher, ajout/suppression, progression du jour
- Onglet « Stats » : progression 7/30 jours, séries, total, jours parfaits, historique 14 jours
- Auto-mise à jour depuis les GitHub Releases (`tear360/ObjectifQuotidien`)
