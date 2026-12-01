# Lagune de la tortue (kevtortue)

Casse-tête de logique au bord d'une lagune d'Afrique de l'Ouest. Chaque case numérotée est le germe
d'une île de cette taille ; on peint l'eau autour, d'un toucher. Trois règles : toute l'eau se tient
d'un seul tenant, jamais de carré d'eau 2×2, et chaque île contient un seul nombre. Un toucher peint
l'eau, un deuxième marque du sable sûr (un bout d'île), un troisième efface. Kémi, la tortue marine,
accompagne la partie.

« Lagune de la tortue » est un nom de travail : le nom public reste à choisir.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevtortue/releases/latest/download/kevtortue.apk)

## Le parti pris

Le genre est dominé par des jeux bien faits mais plombés par la publicité. Celui-ci est aussi soigné
et plus juste :

- aucune publicité imposée, pas de vies, pas d'attente, pas de compte, pas de connexion ;
- annuler, l'indice et recommencer sont gratuits et sans limite ;
- chaque lagune a une seule solution, trouvable sans deviner (vérifié par le solveur dans les tests) ;
- l'indice ne joue pas à ta place : il désigne une case et explique le raisonnement (« cette île a sa
  taille : tout autour, c'est de l'eau ») ;
- un échec nomme la règle enfreinte (carré d'eau, eau coupée, île trop grande…), montre les cases en
  faute et s'annule d'un toucher ;
- la couleur n'est jamais seule : vaguelettes pour l'eau, grains pour le sable, hachures pour la faute,
  et la palette est vérifiée pour les trois daltonismes.

Contenu : 60 niveaux figés en 6 étapes (Lagune Ébrié, Delta du Saloum, Lac Nokoué, Baie de Loango, Île
de Poilão, Archipel des Bijagós ; les 4 premiers apprennent les règles par l'action, une à la fois), des
lagunes sans fin ensuite, un nid qui éclot toutes les 10 victoires, des nouveautés annoncées à l'avance
(grandes îles, récifs, îles mystère), et une marée du jour qui fait grandir une série.

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : règles, déductions pas à pas, solveur exhaustif, générateur, campagne, sauvegarde, scène animée, palette, déroulé d'une partie |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La scène (`core/scene`) est une frise chronologique
en Kotlin pur que l'écran lit à chaque image : le plateau ne redessine que pendant une animation.
Les 60 niveaux de la route sont figés dans `CampaignLevels.kt` ; les tests vérifient pour chacun que la
solution est unique (solveur exhaustif) et qu'elle se trouve par déduction, avec une difficulté qui monte
d'une étape à l'autre. L'outil `core/src/jvmTest/.../outils/FigerRoute.kt` (`KEV_FIGER=1`) les régénère.

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, solveur, campagne, sauvegarde, scène)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, parcours d'interface complet
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes (et variante de saison) et écrans de démarrage
```

Sans SDK Android, seuls `kit:core` et `core` sont inclus : ils se compilent et se testent partout.

## Qualité

La CI bloque sur : ktlint, detekt, tests du moteur avec couverture, tests de présentation, parcours
d'interface complet sur bureau, APK signé et contrôlé (paquet, version, aucune permission réseau),
parcours instrumenté sur émulateur Android avec captures, puis compilation et démarrage sur simulateur
iPhone. Les contrôles d'ergonomie sont automatisés : un seul écran avant de jouer, premier geste en
moins de dix secondes, bouton principal sous le pouce, cibles d'au moins 44 dp, contraste des textes,
simulation des daltonismes.

La version est dans le fichier `VERSION`. Pour signer l'APK avec la clé de Kevin, ajouter les secrets
`ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux, l'APK est signé avec une
clé de debug.

## Crédits

Polices Fredoka et Nunito (SIL Open Font License). Sons, musique, icône et illustrations créés pour
le jeu, par synthèse et dessin en code.
