<div align="center">

# H2eau

**Application Android de rappels d'hydratation, entièrement locale.**

Aucun compte, aucun serveur, aucune permission Internet : les données restent sur l'appareil.

![Android 8+](https://img.shields.io/badge/Android-8%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)
![Version](https://img.shields.io/badge/version-1.0.0-6EC1FF)
![Langues](https://img.shields.io/badge/langues-FR%20%7C%20EN%20%7C%20DE-black)

<img src="cuve-v2-1-ecrans.png" width="760" alt="Écrans de H2eau : suivi du jour, série et boutique">

</div>

---

## Fonctionnalités

- **Objectif quotidien** calculé à partir du poids, de l'activité physique et de la température.
- **Rappels adaptatifs** : fréquence ajustée selon l'avance ou le retard, aucune notification pendant la nuit.
- **Saisie depuis la notification** sans ouvrir l'application.
- **Série, gels et coffres** pour encourager la régularité.
- **Mascotte personnalisable** avec 12 apparences.
- **Statistiques** hebdomadaires et mensuelles, avec comparaison à la semaine précédente.
- **Widgets** pour l'écran d'accueil et suivi dans la Now Bar sous Android 16.
- **Trois langues** : français, anglais et allemand, choisies au premier lancement.

## Installation

Téléchargez l'APK depuis la page [Releases](../../releases), ouvrez-le sur l'appareil et autorisez l'installation depuis cette source. Les mises à jour s'installent par-dessus la version existante sans perte de données.

## Compilation

```powershell
.\gradlew.bat assembleDebug
```

Pour une version release signée, copiez `keystore.properties.example` en `keystore.properties` (exclu du dépôt), renseignez-le, puis :

```powershell
.\gradlew.bat assembleRelease
```

Tests unitaires : `.\gradlew.bat testDebugUnitTest`.
