<div align="center">

<img src="docs/icon.svg" width="96" alt="Icône H2eau">

# H2eau

**Rappels d'hydratation pour Android™, avec une mascotte qui réagit à ce que l'on boit.**

L'objectif du jour est calculé à partir du profil, les rappels s'adaptent au rythme de la journée et chaque verre se note en un geste. Sans compte, sans publicité : les données restent sur l'appareil.

[![Version](https://img.shields.io/github/v/release/zoltex999/h2eau?label=version&color=6EC1FF)](https://github.com/zoltex999/h2eau/releases)
![Android 8+](https://img.shields.io/badge/Android-8%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)
![Hors ligne](https://img.shields.io/badge/hors%20ligne-100%25-black)
[![Licence](https://img.shields.io/badge/licence-PolyForm%20NC-lightgrey)](LICENSE.md)

<br>
<a href="https://github.com/zoltex999/h2eau/releases/latest/download/H2eau.apk"><img src="docs/install.svg" width="350" alt="Installer H2eau"></a>
<br>

<img src="docs/store/strip.png" width="100%" alt="Boire assez chaque jour avec des rappels et un objectif calculé, statistiques de la semaine et du rythme du jour, série avec coffres et apparences à débloquer">

</div>

---

## Fonctionnalités

<table>
<tr><td width="56" align="center"><img src="docs/icons/goal.svg" width="32" alt=""></td><td><b>Objectif quotidien</b><br>Calculé à partir du poids, puis ajusté selon l'activité physique et la chaleur du jour.</td></tr>
<tr><td width="56" align="center"><img src="docs/icons/bell.svg" width="32" alt=""></td><td><b>Rappels adaptatifs</b><br>Plus rapprochés en cas de retard, repoussés après un verre, et suspendus pendant la nuit.</td></tr>
<tr><td width="56" align="center"><img src="docs/icons/quick.svg" width="32" alt=""></td><td><b>Saisie depuis la notification</b><br>Les contenants favoris s'ajoutent directement depuis le rappel, sans ouvrir l'application.</td></tr>
<tr><td width="56" align="center"><img src="docs/icons/streak.svg" width="32" alt=""></td><td><b>Série, gels et coffres</b><br>Un coffre tous les 7 jours d'affilée et des gels pour protéger la série un jour manqué.</td></tr>
<tr><td width="56" align="center"><img src="docs/icons/mascot.svg" width="32" alt=""></td><td><b>Mascotte</b><br>Une goutte en pixel art qui change d'état selon l'hydratation, avec 12 apparences à débloquer.</td></tr>
<tr><td width="56" align="center"><img src="docs/icons/stats.svg" width="32" alt=""></td><td><b>Statistiques</b><br>Vue hebdomadaire et mensuelle, rythme du jour comparé à l'idéal et à la semaine précédente.</td></tr>
<tr><td width="56" align="center"><img src="docs/icons/widget.svg" width="32" alt=""></td><td><b>Widgets</b><br>Deux widgets d'écran d'accueil avec le niveau de la cuve, et un suivi dans la Now Bar sous Android 16.</td></tr>
<tr><td width="56" align="center"><img src="docs/icons/globe.svg" width="32" alt=""></td><td><b>Langues</b><br>Français, anglais et allemand, choisis au premier lancement puis dans les réglages du téléphone.</td></tr>
</table>

## Confidentialité

<img src="docs/icons/lock.svg" width="32" alt="" align="left">

Aucun compte, aucune publicité, aucune télémétrie et aucune permission Internet. Permissions demandées : notifications, alarmes exactes, démarrage du téléphone (pour reprogrammer les rappels) et vibration.

## Installation

1. Télécharger `H2eau.apk` depuis la [dernière release](https://github.com/zoltex999/h2eau/releases/latest) sur le téléphone (Android 8 ou plus récent).
2. Ouvrir le fichier et autoriser l'installation quand Android le demande.
3. Choisir la langue, renseigner le poids et les horaires, puis autoriser les notifications.

Une nouvelle version s'installe par-dessus la précédente sans perte de données. L'app ne se met jamais à jour automatiquement.

## Compilation

Prérequis : JDK 17 ou supérieur et SDK Android 37.2.

```powershell
.\gradlew.bat assembleDebug
```

```powershell
.\gradlew.bat testDebugUnitTest
```

Pour un APK release, copier `keystore.properties.example` en `keystore.properties` (ignoré par git) et y renseigner la clé de signature. Sans ce fichier, `assembleRelease` refuse de signer. Conserver la même clé et incrémenter `versionCode` permet d'installer les mises à jour sans perte de données.

## Stack technique

Kotlin, Jetpack Compose, Room, DataStore, Glance, AlarmManager.

## Licences

Code source sous [PolyForm Noncommercial 1.0.0](LICENSE.md) : utilisation, modification et redistribution libres, à l'exclusion de tout usage commercial. Copyright Zoltex.

Polices [Unbounded](app/src/main/assets/licenses/OFL-unbounded.txt) et [Inter](app/src/main/assets/licenses/OFL-inter.txt) sous SIL Open Font License 1.1.

Android est une marque de Google LLC. Le robot Android est reproduit ou modifié à partir d'une ressource créée et partagée par Google, utilisée selon les conditions de la licence [Creative Commons Attribution 3.0](https://creativecommons.org/licenses/by/3.0/).
