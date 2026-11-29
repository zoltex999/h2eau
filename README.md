<div align="center">

# H2eau

**Une petite goutte en pixel art qui vit dans ton téléphone et te rappelle de boire. Elle craquelle quand tu oublies, elle saute de joie quand tu bois.**

Pas de compte, pas de serveur, pas d'accès Internet : tout reste sur ton téléphone.

![Android 8+](https://img.shields.io/badge/Android-8%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)
![100 % local](https://img.shields.io/badge/donn%C3%A9es-100%25%20local-6EC1FF)
![FR EN DE](https://img.shields.io/badge/langues-FR%20%7C%20EN%20%7C%20DE-black)

<img src="cuve-v2-1-ecrans.png" width="760" alt="Les écrans de H2eau : la cuve, la streak et la boutique">

</div>

---

## Pourquoi

Les applis pour boire de l'eau sont soit tristes, soit bourrées de pubs. H2eau emprunte ce qui marche chez Duolingo (une mascotte qui réagit, une streak, des coffres) et l'applique à un seul geste : boire un verre.

## Ce qu'elle fait

- 💧 **La cuve** : elle est pleine au réveil et se vide à chaque verre. Ton objectif vient de ton poids, de ton sport du jour et de la chaleur.
- 🔔 **Des rappels qui s'adaptent** : plus rapprochés quand tu prends du retard, repoussés si tu viens de boire, et jamais la nuit.
- 😤 **Des notifs pince-sans-rire** : « Le Sahara t'envoie ses salutations. » Tu notes +250 ou +500 ml sans ouvrir l'app.
- 🔥 **Streak, gels et coffres** : un coffre tous les 7 jours, une roue gratuite chaque jour, des gels pour sauver un jour raté.
- 🎩 **12 skins** pour la goutte : casquette, couronne, néon, ange… Elle s'endort le soir et lâche une émote de temps en temps.
- 📊 **Stats** : semaine, mois, ton rythme du jour face à l'idéal et la comparaison avec la semaine dernière.
- 🏠 **Widget** : réservoir et goutte sur l'écran d'accueil, plus le suivi dans la Now Bar sur Android 16.
- 🌍 **Trois versions** : français, anglais et allemand, installables côte à côte.

## Installer

Récupère l'APK, ouvre-le sur ton téléphone et autorise l'installation d'applis inconnues. Les mises à jour s'installent par-dessus sans perdre tes données.

## Compiler

```powershell
.\gradlew.bat assembleDebug
```

Pour la release signée, copie `keystore.properties.example` en `keystore.properties` (jamais commité), remplis-le, puis :

```powershell
.\gradlew.bat assembleRelease
```

Tests : `.\gradlew.bat testDebugUnitTest`.
