# H2eau

App Android perso qui rappelle de boire de l'eau. Kotlin, Jetpack Compose, 100 % locale, aucune permission Internet.

## Build

Il faut un JDK 17 ou plus et le SDK Android (plateformes 36 et 37.2). Depuis la racine, dans PowerShell :

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.12.8-hotspot"
.\gradlew.bat clean testFrDebugUnitTest assembleFrDebug assembleEnDebug assembleDeDebug
Copy-Item app\build\outputs\apk\fr\debug\app-fr-debug.apk H2eau.apk -Force
Copy-Item app\build\outputs\apk\en\debug\app-en-debug.apk H2eau-EN.apk -Force
Copy-Item app\build\outputs\apk\de\debug\app-de-debug.apk H2eau-DE.apk -Force
```

La première ligne n'est utile que si `JAVA_HOME` pointe vers un JDK incomplet.

Trois versions séparées : `H2eau.apk` (français), `H2eau-EN.apk` (anglais) et `H2eau-DE.apk` (allemand). Chacune a son propre identifiant, elles peuvent donc être installées côte à côte.

## Release signée

Le build release est minifié par R8 et signé avec une clé qui ne quitte jamais ta machine. Copie `keystore.properties.example` en `keystore.properties` à la racine (ignoré par git) et remplis-le, puis :

```powershell
.\gradlew.bat assembleRelease
```

Sans `keystore.properties`, le build release s'arrête avec un message clair au lieu de retomber sur la clé debug. Garde toujours le même `applicationId`, la même clé et un `versionCode` qui augmente : les mises à jour s'installent alors par-dessus, sans perdre les données.

## Installation manuelle

1. Copie `H2eau.apk` sur le téléphone (câble USB, Quick Share ou Drive).
2. Ouvre-le depuis Mes fichiers et autorise cette appli à installer des applis inconnues quand One UI le demande.
3. Appuie sur Installer, puis ouvre H2eau.

Au premier lancement, accepte les notifications et les alarmes exactes, puis passe la batterie de H2eau en « Non limité ».

## Tests

Les tests JVM de la logique (objectif, rythme, mascotte, planification des rappels, streak, économie, grilles pixel) sont dans `app/src/test` :

```powershell
.\gradlew.bat testFrDebugUnitTest
```
