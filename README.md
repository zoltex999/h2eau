# H2eau

App Android perso qui rappelle de boire de l'eau. Kotlin, Jetpack Compose, 100 % locale, aucune permission Internet.

## Build

Il faut un JDK 17 ou plus et le SDK Android (plateformes 36 et 37.2). Depuis la racine, dans PowerShell :

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.12.8-hotspot"
.\gradlew.bat clean testDebugUnitTest assembleDebug
Copy-Item app\build\outputs\apk\debug\app-debug.apk H2eau.apk -Force
```

La première ligne n'est utile que si `JAVA_HOME` pointe vers un JDK incomplet.

## Installation manuelle

1. Copie `H2eau.apk` sur le téléphone (câble USB, Quick Share ou Drive).
2. Ouvre-le depuis Mes fichiers et autorise cette appli à installer des applis inconnues quand One UI le demande.
3. Appuie sur Installer, puis ouvre H2eau.

Au premier lancement, accepte les notifications et les alarmes exactes, puis passe la batterie de H2eau en « Non limité ».

## Tests

Les tests JVM de la logique (objectif, rythme, mascotte, planification des rappels, streak, économie, grilles pixel) sont dans `app/src/test` :

```powershell
.\gradlew.bat testDebugUnitTest
```
