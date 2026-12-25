<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/banner-dark.svg">
    <img src=".github/assets/banner-light.svg" alt="TelecomHand" width="100%">
  </picture>
</p>

<p align="center">
  <b>Pilotez votre PC Windows, votre machine Linux ou votre TV RaspyTV depuis votre téléphone Android.</b><br>
  Pavé tactile · clavier · télécommande TV · manette PS4 · réseau privé ou Tailscale
</p>

<p align="center">
  <a href="https://github.com/0x80070006/TelecomHand/releases/latest"><img alt="version" src="https://img.shields.io/github/v/release/0x80070006/TelecomHand?style=flat-square&label=version&color=22D3EE&labelColor=1B2130"></a>
  <img alt="Android · Windows · Linux · Raspberry Pi" src="https://img.shields.io/badge/Android%20%C2%B7%20Windows%20%C2%B7%20Linux%20%C2%B7%20Pi-1B2130?style=flat-square">
  <img alt="licence MIT" src="https://img.shields.io/badge/licence-MIT-1B2130?style=flat-square">
</p>

<p align="center">
  <a href="#télécharger">Télécharger</a> ·
  <a href="#ajouter-un-appareil">Ajouter un appareil</a> ·
  <a href="#installer-lagent">Installer l'agent</a> ·
  <a href="#sécurité-et-confidentialité">Sécurité</a>
</p>

<p align="center">
  <img src="docs/images/v1.12/raspytv-remote.png" alt="Télécommande RaspyTV" width="250">
  <img src="docs/images/v1.12/raspytv-apps.png" alt="Applications et jeux" width="250">
  <img src="docs/images/v1.10/home-windows.png" alt="Pavé tactile" width="250">
</p>

## Fonctionnalités

| | |
|---|---|
| **Pavé tactile et clavier** | Pointeur, clics, glisser-déposer, défilement à deux doigts, saisie de texte et touches spéciales. |
| **Télécommande RaspyTV** | Croix directionnelle, lecture en cours, volume, sortie audio et casques Bluetooth, alimentation du Pi. Utilisable à une main, sans regarder : rien ne bouge, chaque commande vibre, les boutons de volume du téléphone règlent la TV. |
| **Applications et jeux** | Lance les applications de RaspyTV et les jeux Moonlight de votre PC, avec leurs jaquettes. |
| **Aperçu de l'écran** | L'écran distant en direct sur le téléphone. |
| **Raccourcis Windows** | Démarrer, verrouillage, changement de fenêtre, capture, copier/coller. Sortie audio sur Linux. |
| **Manette PS4** | Une DualShock 4 jumelée au Pi pilote RaspyTV, puis redevient une manette pendant un jeu Moonlight. |

## Télécharger

| Plateforme | Fichier |
| --- | --- |
| Android | [TelecomHand-Android-v1.13.0.apk](https://github.com/0x80070006/TelecomHand/releases/download/v1.13.0/TelecomHand-Android-v1.13.0.apk) |
| Raspberry Pi | [TelecomHand-RaspberryPi-v1.13.0.tar.gz](https://github.com/0x80070006/TelecomHand/releases/download/v1.13.0/TelecomHand-RaspberryPi-v1.13.0.tar.gz) |
| Windows x64 | [TelecomHand-Windows-x64-v1.9.0.zip](https://github.com/0x80070006/TelecomHand/releases/download/v1.9.0/TelecomHand-Windows-x64-v1.9.0.zip) |

[Toutes les releases](https://github.com/0x80070006/TelecomHand/releases) · [Historique des versions](CHANGELOG.md)

Android demande d'autoriser l'installation depuis cette source. La mise à jour s'installe par-dessus la v1.11.0 ou plus récente ; avant, désinstallez d'abord l'ancienne version (sa signature était différente).

L'agent Windows de la v1.9.0 reste compatible, mais il n'a pas les protections ajoutées à l'agent depuis la v1.12.0 : pour en profiter, lancez-le [depuis les sources](#construire-depuis-les-sources).

## Comment ça marche

TelecomHand a deux parties :

1. **L'application Android**, que vous tenez en main.
2. **Un agent**, petit programme Python installé sur la machine à piloter (PC Windows, Linux ou Raspberry Pi). Il reçoit les commandes du téléphone et les exécute : déplacer la souris, taper du texte, changer le volume…

Le téléphone et la machine doivent être sur le même réseau privé : votre Wi-Fi, ou un réseau Tailscale pour piloter à distance. L'agent n'accepte que les appareils qui connaissent son **code d'accès**, créé au hasard à l'installation.

L'application s'adapte à la machine : si l'agent tourne sur un Raspberry Pi équipé de RaspyTV, elle bascule d'elle-même en **mode RaspyTV**. Sinon, elle affiche le **mode classique**, pavé tactile et clavier.

## Les deux modes

<details>
<summary><b>Mode RaspyTV</b> : télécommande, lecture, volume, audio, applications, alimentation</summary>


RaspyTV est une interface de TV maison pour Raspberry Pi (applications vidéo, musique, photos, jeux en streaming). Dès que l'application s'y connecte, elle affiche une vraie télécommande. Aucun réglage n'est nécessaire.

<p align="center">
  <img src="docs/images/v1.12/raspytv-remote.png" alt="Télécommande RaspyTV" width="300">
</p>

#### La télécommande

La page ne défile pas et rien n'y change de place : après quelques soirées, on la pilote sans la regarder.

- **Croix directionnelle et OK** : on se déplace de tuile en tuile comme avec une télécommande de TV. Maintenez une direction pour faire défiler une longue liste sans tapoter. Chaque appui vibre, OK plus franchement que les directions.
- **Retour**, **Accueil** et **Lecture/Pause** : les trois grands boutons du bas, sous le pouce.
- **Boutons de volume du téléphone** : ils règlent le volume de la TV tant que l'application est ouverte.
- **Muet** : coupe ou remet le son (sur les captures, prises avec la v1.12, ce bouton s'appelle encore « Barre »).
- **Options (△)** : commandes du lecteur pendant une vidéo, recherche sinon.
- **Panneau** : ouvre sur la TV le panneau rapide (lecture, son, manette), le même que l'appui long sur PS de la manette.
- **Réglages** : ouvre les paramètres de RaspyTV.

En haut, la pastille indique la batterie de la manette DualShock 4 connectée au Pi. Le bouton ⏻ ouvre l'alimentation.

#### Lecture en cours

En haut, une ligne de hauteur fixe montre la jaquette, le titre et l'application. Un toucher ouvre la barre de lecture, à glisser pour avancer ou reculer, avec Précédent, Lecture/Pause et Suivant.

<p align="center">
  <img src="docs/images/v1.12/raspytv-media.png" alt="Lecture en cours" width="300">
</p>

#### Volume

La jauge centrale se **glisse** pour régler le volume d'un geste ; **− / +** le changent par crans de 5 %, en continu si on maintient le doigt. Un **appui long** sur la jauge coupe ou rétablit le son ; un simple toucher ne fait rien. Le réglage passe par RaspyTV : l'indicateur de volume s'affiche aussi sur la TV.

#### Sortie audio et casque Bluetooth

<p align="center">
  <img src="docs/images/v1.10/raspytv-audio.png" alt="Choix de la sortie audio" width="300">
</p>

Le bouton de son (ici « TV ») ouvre la liste des sorties : téléviseur en HDMI, prise jack du Pi, casque USB… La sortie active est cochée. Les casques Bluetooth déjà jumelés au Pi apparaissent en dessous : **Se connecter** les relie et y bascule le son.

#### Applications et jeux

<p align="center">
  <img src="docs/images/v1.12/raspytv-apps.png" alt="Applications et jeux Moonlight" width="300">
</p>

L'onglet **Apps** réunit les applications de RaspyTV, à leurs couleurs ; celle qui est ouverte est entourée. Un toucher l'ouvre sur la TV et ramène à la télécommande. En dessous, les jeux de votre PC disponibles en streaming via **Moonlight**, avec leur jaquette.

#### Alimentation

<p align="center">
  <img src="docs/images/v1.10/raspytv-power.png" alt="Redémarrer ou éteindre le Pi" width="300">
</p>

Redémarrer ou éteindre le Raspberry Pi se fait **en deux temps** : on choisit, puis on confirme. Un toucher égaré n'éteint rien. Après un redémarrage, la télécommande se reconnecte seule.

#### Souris et clavier

<p align="center">
  <img src="docs/images/v1.10/raspytv-mouse.png" alt="Onglet Souris" width="250">
  <img src="docs/images/v1.10/raspytv-keyboard.png" alt="Onglet Clavier" width="250">
</p>

Les onglets du bas donnent accès au **pavé tactile** (pour un site web qui ne se pilote pas à la croix) et au **clavier** (recherche, identifiants, touches spéciales). Le champ de saisie est en bas, juste au-dessus du clavier du téléphone, qui s'ouvre tout seul ; ↵ valide et vide le champ.

Sans connexion, un bandeau en donne la raison (appareil injoignable, code refusé, connexion perdue) avec un bouton **Réessayer**. L'application se reconnecte seule au retour au premier plan et quand le téléphone change de réseau.

</details>

<details>
<summary><b>Mode classique</b> (Windows, Linux) : pavé tactile, Plus, raccourcis</summary>


<p align="center">
  <img src="docs/images/v1.10/home-windows.png" alt="Pavé tactile" width="250">
  <img src="docs/images/v1.10/more.png" alt="Écran Plus" width="250">
  <img src="docs/images/v1.10/shortcuts-windows.png" alt="Raccourcis Windows" width="250">
</p>

#### Pavé tactile

| Geste | Effet |
| --- | --- |
| Glisser un doigt | Déplacer le pointeur |
| Toucher | Clic gauche |
| Maintenir puis glisser | Glisser-déposer |
| Deux doigts | Défiler |
| Rail à droite | Défiler : lent près du centre, rapide en bout de course |

Les boutons du bas : clic gauche, clic droit, clavier et **Plus**.

#### Plus

Volume, lecture en cours (précédent, pause, suivant), lanceur d'applications, et l'accès à :

- **Écran** : l'aperçu en direct de l'écran distant ;
- **Raccourcis** : sur Windows, Démarrer, Ctrl et Alt maintenus, verrouillage, changement de fenêtre, bureau, capture, copier/coller… ; sur Linux, le choix de la sortie audio.

<p align="center">
  <img src="docs/images/v1.10/screen-preview.png" alt="Aperçu de l'écran distant" width="250">
</p>

</details>

## Ajouter un appareil

<p align="center">
  <img src="docs/images/v1.10/devices.png" alt="Liste des appareils" width="250">
  <img src="docs/images/v1.10/add-device.png" alt="Ajouter un appareil" width="250">
</p>

1. Installez l'agent sur la machine à piloter (voir ci-dessous). À la fin, il affiche son **adresse IP**.
2. Dans l'application, touchez ⚙ puis **Ajouter un appareil**.
3. Choisissez le système, donnez un nom, saisissez l'adresse IP et le **code d'accès**. Gardez le port `45870`.

Le code d'accès se trouve dans le fichier `config.json` de l'agent :

- Raspberry Pi / Linux : `~/.local/share/telecomhand/config.json` ;
- Windows : `config.json`, à côté de l'agent.

Vous pouvez enregistrer plusieurs appareils et passer de l'un à l'autre en touchant le nom en haut de l'écran.

## Installer l'agent

### Raspberry Pi (et RaspyTV)

Téléchargez l'archive Raspberry Pi, puis :

```bash
tar -xzf TelecomHand-RaspberryPi-v1.13.0.tar.gz
cd client/raspberry-pi
chmod +x install.sh
./install.sh
```

L'installateur met en place le service `telecomhand`, qui démarre avec le Pi, et le service `telecomhand-gamepad`. Fonctionne sous Wayland (labwc) et X11. Détails et diagnostic : [client/raspberry-pi/LISEZ-MOI.md](client/raspberry-pi/LISEZ-MOI.md).

**Manette DualShock 4 :** le service `telecomhand-gamepad` transforme une manette PS4 jumelée en Bluetooth en télécommande de RaspyTV : croix pour naviguer, ✕ pour valider, PS pour l'accueil, PS maintenu pour le panneau rapide, L1/R1 pour le volume. Pendant un jeu Moonlight, la manette redevient une manette de jeu. La table complète des boutons est dans le LISEZ-MOI.

### Windows

Décompressez l'archive Windows et lancez `Installer-service-Windows.cmd` et acceptez la demande UAC (démarrage avec Windows), ou `TelecomHand-Windows.exe` pour un essai ; au premier lancement, n'autorisez que les « Réseaux privés ». Voir [client/windows/LISEZ-MOI.txt](client/windows/LISEZ-MOI.txt).

## Sécurité et confidentialité

- Le code d'accès est **aléatoire** et créé à la première installation. Les agents refusent l'ancien code par défaut `telecomhand`. Si vous mettez à jour un très vieil agent, remplacez-le par un code unique d'au moins 16 caractères.
- Le trafic n'est **pas chiffré** : n'exposez jamais les ports `45870` et `45871` sur Internet. Sur un Wi-Fi partagé (invités, colocation), quelqu'un qui écoute le réseau peut lire le code d'accès ; Tailscale chiffre tout le trafic, c'est la solution recommandée hors de chez soi.
- L'agent n'accepte que les adresses du réseau local, de Tailscale et de la machine elle-même. La liste se règle avec `allowed_networks` dans `config.json`. Chaque code faux impose un délai croissant (jusqu'à 30 s) avant le suivant.
- Sur le téléphone, les codes d'accès sont exclus de la sauvegarde Google et du transfert vers un nouvel appareil.
- Sur le Raspberry Pi, `install.sh` n'autorise sans mot de passe que `systemctl reboot` et `systemctl poweroff`, pour le menu Alimentation.
- Le code d'accès, les fichiers `config.json` et toute donnée personnelle restent hors de Git (voir `.gitignore`).
- Les captures de ce README ont été faites sur un émulateur, avec un agent de démonstration et des données fictives (morceau, jeux, appareils).

## Construire depuis les sources

| Composant | Technologie | Dossier |
| --- | --- | --- |
| Application Android | Kotlin, Jetpack Compose, Material 3, Coil | `app/` |
| Agent (Windows, Linux, Raspberry Pi) | Python 3 | `client/` |
| Service manette DualShock 4 | Python 3, evdev, GTK layer-shell | `client/raspberry-pi/` |

Application Android, avec le SDK Android et un JDK 17 :

```bash
./gradlew assembleDebug
```

L'APK est produit dans `app/build/outputs/apk/debug/` (sous Windows : `gradlew.bat`).

Agent : `pip install -r client/requirements.txt`, puis `python client/telecomhand_client.py`. Pour lister les jeux Moonlight sur le Pi, définissez `TELECOMHAND_MOONLIGHT_HOST` avec l'adresse de votre serveur Sunshine. Aucune adresse personnelle n'est intégrée au code.

<details>
<summary>Protocole (pour les curieux)</summary>

L'application envoie des lignes JSON sur le port TCP `45870`, chacune avec le code d'accès, après un `{"type": "hello"}` qui renvoie la version du protocole (6 depuis la v1.12). En protocole 6, l'agent répond `pong` aux `ping` quand le `hello` le demande, et accepte le code d'accès dans l'en-tête HTTP `X-TelecomHand-Token`. Le port `45871` sert en HTTP l'aperçu d'écran et l'état de la machine.

| Commandes | Rôle |
| --- | --- |
| `move`, `click`, `scroll`, `button_down`, `button_up` | Souris |
| `key`, `text`, `hotkey`, `key_down`, `key_up` | Clavier |
| `volume`, `media_control`, `audio_output` | Son et lecture |
| `launch_app`, `launch_game` | Lanceur |
| `tv`, `tv_media`, `tv_volume`, `system_power` | RaspyTV (protocole 5) |

| Pages HTTP | Contenu |
| --- | --- |
| `/screen.jpg` | Aperçu de l'écran |
| `/remote-state.json` | Applications, jeux, lecture |
| `/tv-state.json` | État RaspyTV : lecture, volume, sorties audio, manette |
| `/tv-art`, `/app-icon`, `/game-image` | Jaquette, icônes, jaquettes de jeux |

</details>

## Signaler un problème

Ouvrez une [issue](https://github.com/0x80070006/TelecomHand/issues) avec la version de
l'application, la version de l'agent, le système piloté (Windows, Linux, Raspberry Pi) et le
type de réseau (Wi-Fi local ou Tailscale). Ne collez jamais votre code d'accès.

## Licence

Code sous licence MIT : [LICENSE](LICENSE). Les logos d'applications et composants tiers restent la propriété de leurs auteurs.
