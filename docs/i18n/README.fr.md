<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/fr/banner-dark.webp">
  <img src="../images/fr/banner-light.webp" alt="XGO | Personnalisez X sur Android" width="100%">
</picture>

[English](../../README.md) &ensp; [简体中文](README.zh-Hans.md) &ensp; [日本語](README.ja.md) &ensp; [한국어](README.ko.md) &ensp; [Deutsch](README.de.md) &ensp; **Français** &ensp; [العربية](README.ar.md)

<a href="https://github.com/EggFine/XGO/releases"><img src="../images/xgo.svg" alt="XGO Canary 0.6.0"></a>
<img src="../images/android.svg" alt="Android 13+">
<img src="../images/api.svg" alt="libxposed API 102">
<img src="../images/x.svg" alt="X 12.54.2-prod.01">

XGO est un module LSPosed pour personnaliser X (Twitter) sur Android. Personnalisez le fil d’accueil, la barre du bas, le menu latéral, la recherche et les raccourcis de votre profil.

**[Installation](#installation)** &emsp; [Fonctions](#fonctions) &emsp; [Questions fréquentes](#questions-fréquentes) &emsp; [Compilation](#compilation) &emsp; [Signaler un problème](https://github.com/EggFine/XGO/issues/new)

</div>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/fr/app-dark.webp">
  <img src="../images/fr/app-light.webp" alt="Les catégories de XGO, l’aperçu de la barre du bas et les trois modes de recherche" width="100%">
</picture>

<sub>Ces captures montrent les réglages en mode aperçu dans XGO. Les onglets et les menus proposés par X dépendent de votre compte.</sub>

## Fonctions

- **Fil d’accueil** Deux colonnes, cartes de lecture ou un post par écran. En mode immersif, balayez verticalement pour les posts et horizontalement pour les photos. La flèche en haut à gauche contrôle l’en-tête. Sur les vidéos, le bouton en haut à droite masque ou affiche la légende et les actions. La barre noire reste en bas. Si X affiche une traduction, vous pouvez revenir à l’original.
- **Filtres du fil** Réglez séparément Pour vous et Abonnements, même en affichage d’origine. Filtrez les publicités signalées, reposts, citations, réponses, liens et types de médias. Les préréglages conservent vos mots-clés, comptes, domaines et exceptions. Suspendez ou réinitialisez un seul fil à la fois.
- **Actions des posts** En plein écran, réorganisez ou masquez les actions. Réglez séparément les compteurs, le champ de réponse et l’avatar. Épinglez vos pages de réglages favorites en haut.
- **Enregistrer les médias** Sur les posts publics éligibles de l’accueil, touchez l’icône de téléchargement pour choisir une photo, toutes les photos ou un MP4 autorisé. Android les enregistre dans `Download/XGO`. Les médias protégés ou restreints sont exclus.
- **Compatibilité** Le rapport facultatif affiche les fonctions reconnues, les filtres appliqués et les retours à l’affichage d’origine. Il ne contient que des états et des compteurs, effacés quand le processus de X se termine.
- **Profils** Dans Fonctionnalités → Profils, enregistrez jusqu’à 12 configurations avec leurs listes sur cet appareil. Vérifiez les différences, appliquez les catégories de votre choix et annulez le dernier changement avant toute autre modification. En mode aperçu, vous pouvez enregistrer un profil local sans modifier X.
- **Raccourcis** Choisissez et classez vos interrupteurs en haut de la page des fonctionnalités. Modifiez-les aussi dans les résultats de recherche.
- **Lecture** Prévisualisez la taille du texte et l’interligne des vues personnalisées. Le mode gaucher déplace les actions à gauche en plein écran. La vue d’origine de X reste inchangée.
- **Transfert de profils** Exportez des profils ou les réglages actuels en JSON non chiffré. Les listes de filtrage sont exclues par défaut. L’import ajoute des copies sans les appliquer. Un profil sans listes conserve les listes locales.
- **Tester les filtres** Comparez les deux fils avec un texte, un compte, une URL ou un type de post et voyez pourquoi le post est affiché ou masqué. Les saisies restent en mémoire.
- **Barre du bas** Masquez ou réorganisez les onglets disponibles, y compris Grok. Centrez le bouton de publication. Conservez les pastilles de X, affichez un point ou masquez les pastilles.
- **Menu latéral** Choisissez les entrées une par une ou appuyez sur **Essentiels** pour ne garder que les plus courantes. Vous pouvez aussi tout afficher ou tout masquer.
- **Moi** Ajoutez un dernier onglet qui ouvre votre profil. Placez des raccourcis sous vos informations personnelles, y compris vers les entrées masquées dans le menu latéral.
- **Recherche** Gardez la recherche dans la barre du bas ou déplacez-la en haut de l’accueil. Choisissez ensuite ce qui s’ouvre au toucher.

### Que se passe-t-il quand je touche le champ de recherche ?

| Mode | Écran affiché |
| :--- | :--- |
| **Tendances** | La page Explorer de X et ses sujets du moment. C’est le mode par défaut à la première installation. |
| **Historique de recherche** | Le champ de recherche de X et les recherches récentes disponibles. |
| **Recherche directe** | Un champ vide, sans tendances ni historique. La requête est transmise à X à la validation. |

Le champ du haut masque temporairement l’onglet du bas. Le mode choisi reste le même quand vous déplacez la recherche. La recherche directe conserve l’historique existant et X peut encore enregistrer de nouvelles recherches.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/fr/more-dark.webp">
  <img src="../images/fr/more-light.webp" alt="Visibilité des menus, raccourcis du profil et liste des modifications dans XGO" width="100%">
</picture>

### Garder les menus masqués à portée de main

1. Dans **Fonctions → Menu latéral**, masquez les entrées de votre choix.
2. Dans **Fonctions → Moi**, touchez **Ajouter les menus masqués** ou sélectionnez les raccourcis un par un. Le premier raccourci active l’onglet **Moi**.
3. Fermez complètement X, relancez-le et ouvrez **Moi**. L’importation complète une seule fois la liste de raccourcis existante. Les deux listes restent ensuite indépendantes.

## Installation

Il faut **Android 13 ou une version ultérieure** et **LSPosed avec prise en charge de l’API 102 de libxposed et des préférences à distance**. La version de référence est **X `12.54.2-prod.01`** (`312542001`).

À partir de Canary 0.2.0, XGO vérifie automatiquement chaque fonction sur les autres versions. Si la cible est introuvable ou ambiguë, XGO ignore la fonction concernée et conserve vos réglages. Le contrôle hors ligne de l’APK `12.54.3-prod.01` (`312543001`) reste à confirmer sur appareil.

1. Installez l’APK signé depuis les [versions publiées](https://github.com/EggFine/XGO/releases) ou le [dépôt LSPosed](https://github.com/Xposed-Modules-Repo/com.eggfine.xgo/releases). La [version de débogage](#compilation) utilise une autre signature. Notez vos réglages avant de la désinstaller.
2. Activez XGO. Dans son champ d’application, sélectionnez uniquement X (`com.twitter.android`), puis rouvrez XGO.
3. Choisissez vos réglages dans **Fonctions**. Une fois la connexion établie, ils sont enregistrés automatiquement. Forcez l’arrêt de X et relancez-le pour les appliquer.

> [!TIP]
> La recherche dans **Fonctions** mène directement au réglage voulu. **Modifications** regroupe les changements. **Réinitialiser** agit sur la catégorie ouverte ou, depuis **Modifications**, sur l’ensemble des fonctions.

## Questions fréquentes

<details>
<summary><b>Pourquoi mes réglages sont-ils sans effet ?</b></summary>

Le mode aperçu ne conserve pas les réglages. Vérifiez le numéro de build de X, le champ d’application, la connexion à LSPosed et la prise en charge des préférences à distance. **Chargé** confirme uniquement la présence du module dans le processus principal de X. Si X devient instable, désactivez XGO dans LSPosed et relancez X.

</details>

<details>
<summary><b>Pourquoi la recherche ouvre-t-elle un champ vide ?</b></summary>

Sélectionnez **Fonctions → Recherche → Historique de recherche** et relancez X. **Historique** dans le menu latéral est une autre entrée. Si la recherche native de X ne s’ouvre pas, XGO propose de réessayer et consigne `history_unavailable`. XGO ne lit pas l’historique et ne journalise pas vos recherches.

Si vous aviez masqué les tendances dans une ancienne version, la mise à jour conserve ce comportement. Le champ du haut utilise alors **Recherche directe** et l’onglet du bas **Historique de recherche**. Vous pouvez ensuite modifier le mode indépendamment de la position.

</details>

<details>
<summary><b>Comment changer de langue ?</b></summary>

Dans **Accueil → Apparence → Langue**, choisissez l’une des sept langues ou **Suivre le système**. Les raccourcis et les messages dans X suivent la langue de X.

</details>

<details>
<summary><b>Quels gestes restent disponibles ?</b></summary>

Lorsque XGO dessine sa propre barre, les indicateurs de messages non lus, les appuis simples et les appuis longs sur les onglets habituels restent disponibles. Le balayage entre les onglets et le menu dépliable du bouton flottant sont indisponibles dans cette disposition.

</details>

## Compilation

Installez la plateforme Android SDK 37.2 et un JDK compatible avec le wrapper Gradle. Sous Windows, remplacez `./gradlew` par `gradlew.bat`.

```sh
git clone --recurse-submodules https://github.com/EggFine/XGO.git
cd XGO
./gradlew -PshadowUiPath=vendor/shadow-ui :app:assembleDebug :app:testDebugUnitTest
```

L’APK se trouve dans `app/build/outputs/apk/debug/app-debug.apk`. Pour un dépôt déjà cloné, exécutez `git submodule update --init --recursive`. La commande ci-dessus utilise la révision de shadow-ui fixée par XGO. Sans cette option, Gradle privilégie le dépôt voisin `../shadow-ui`.

<details>
<summary><b>Compatibilité et diagnostic</b></summary>

Le manifeste et les signatures des méthodes ont été vérifiés par analyse statique de cette version de X. Le menu latéral, les raccourcis et la recherche native restent à confirmer sur un appareil connecté à un compte X. La [configuration du module](../../app/src/main/resources/META-INF/xposed) cible uniquement X. L’application de réglages ne demande aucune autorisation d’accès à Internet.

[XNavigation](../../app/src/main/java/com/eggfine/xgo/hook/XNavigation.kt) consigne `navigation_installed` lors de l’enregistrement des hooks. Les événements `classic_rendered` et `glass_rendered` identifient la barre du bas, et `title_rendered` le champ du haut. [DrawerHooks](../../app/src/main/java/com/eggfine/xgo/hook/DrawerHooks.kt) filtre une copie de la liste des menus.

Dans le journal LSPosed, `compatibility_matched` indique une cible retrouvée et `feature_skipped` précise la fonction ignorée et le motif.

Activez **Mesurer l’initialisation** dans Accueil et relancez X. Filtrez le journal LSPosed sur `XGO`. La valeur `event=application_created duration_us=…` indique uniquement la durée de `XApplication.onCreate()` en microsecondes.

Les options figurent dans les fichiers de [navigation](../../app/src/main/java/com/eggfine/xgo/Navigation.kt) et de [préférences des menus](../../app/src/main/java/com/eggfine/xgo/ModuleSettings.kt). Les tests unitaires simulent les appels au profil et à la recherche de X.

</details>

## Projet et soutien

XGO est un projet indépendant, sans affiliation avec X. Il utilise [shadow-ui](https://github.com/EggFine/shadow-ui), [Jetpack Compose](https://github.com/androidx/androidx) et [libxposed](https://github.com/libxposed).

**À propos → Soutenir XGO** propose WeChat Pay, Alipay et USDT. Vous pouvez enregistrer un QR code dans `Pictures/XGO` ou copier l’identifiant Binance. XGO ne déclenche aucun transfert.
