# Objectif Quotidien

Application Android (APK) pour suivre ses objectifs quotidiens, avec une mise à jour automatique via les **GitHub Releases**.

## Fonctionnalités

- **Onglet « Aujourd'hui »**
  - Ajouter / supprimer des objectifs (ex. « Marcher 20 min »)
  - Cocher / décocher chaque objectif, réinitialisé automatiquement chaque jour
  - Barre de progression en temps réel
- **Onglet « Stats »**
  - Progression du jour, moyenne sur 7 jours et 30 jours
  - Série en cours (streak), meilleure série
  - Total des objectifs cochés, nombre de jours parfaits
  - Historique des 14 derniers jours
  - Bouton « Vérifier les mises à jour » + numéro de version
- **Auto-mise à jour**
  - Vérification automatique au lancement (max 1 fois toutes les 6 h) de `https://api.github.com/repos/tear360/ObjectifQuotidien/releases/latest`
  - Comparaison du `tag_name` (ex. `v1.1.0`) avec la version installée
  - Téléchargement de l'asset `.apk` et lancement de l'installateur Android via `FileProvider`
  - Nécessite l'autorisation « Installer des applications inconnues » (Android 8+)

## Construire l'APK

Prérequis : JDK 17, Android SDK (platform 35, build-tools), Gradle 8.7 (wrapper fourni).

```bash
./gradlew assembleRelease
```

Le APK signé se trouve dans `app/build/outputs/apk/release/app-release.apk`.

### Signature de release

Pour que les mises à jour s'installent par-dessus une version existante, **l'APK doit être signé avec la même clé** à chaque release.
Le fichier `keystore.properties` (non versionné) contient :

```properties
storeFile=release.keystore
storePassword=...
keyAlias=...
keyPassword=...
```

Sans ce fichier, le build de release utilise la signature de debug.

## Publier une mise à jour

1. Incrémenter `versionCode` et `versionName` dans `app/build.gradle`.
2. Builder : `./gradlew assembleRelease`.
3. Créer une release GitHub avec le tag `v<versionName>` (ex. `v1.1.0`) et joindre `app-release.apk` comme asset.
4. L'app détectera automatiquement la nouvelle version au prochain lancement (ou via le bouton dans l'onglet Stats).

> Les releases pré-release / brouillons sont ignorées par l'auto-mise à jour.
