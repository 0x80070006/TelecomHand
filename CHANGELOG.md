# Changelog

Toutes les évolutions notables de TelecomHand sont consignées dans ce fichier.

## v1.13.1 — 25 décembre 2026

### Modifié

- Nouvelle icône : une main qui tient une télécommande. Elle remplace aussi celle du client Windows, et suit la teinte choisie dans les réglages. Les icônes à thème d'Android 13 et plus sont prises en charge pour toutes les teintes.

## v1.13.0 — 24 décembre 2026

Accompagne le nouvel accueil et le nouveau panneau de RaspyTV.

### Modifié

- Télécommande RaspyTV : le bouton « Barre » devient « Muet », car la barre latérale de RaspyTV n'existe plus. Le panneau la remplace.
- Manette, quand le panneau de RaspyTV est ouvert :
  - □ met en pause ou relance la lecture affichée dans le panneau ;
  - △ coupe ou remet le son ;
  - L2 et R2 changent de piste ;
  - Share et PS ferment le panneau d'un coup, ○ revient d'une page.
- L1 et R1 règlent le volume par pas de 5 %.

### Ajouté

- L'agent accepte la commande `tv` `mute`.

## v1.12.1 — 21 décembre 2026

### Ajouté

- Lampe Ambilight pilotable depuis l'en-tête de la télécommande RaspyTV, Tailscale compris.

### Corrigé

- Entrée, depuis le clavier du téléphone, valide bien le champ actif de RaspyTV.

## v1.12.0 — 21 décembre 2026

Pensée pour piloter à une main, dans le noir, sans regarder l'écran.

### Modifié

- Télécommande RaspyTV sans défilement :
  - la croix directionnelle ne bouge plus quand une lecture commence ou s'arrête ;
  - Retour, Accueil et Lecture/Pause deviennent trois grands boutons en bas, sous le pouce ;
  - la lecture en cours tient sur une ligne de hauteur fixe ; un toucher ouvre la barre de lecture, Précédent et Suivant.
- Applications et jeux dans un onglet « Apps ». Lancer une application ramène à la télécommande.
- Onglets du bas plus hauts (56 dp), de même largeur, libellés toujours visibles.
- Retour haptique net sur toutes les commandes, plus marqué pour OK et les clics que pour les directions.
- Volume :
  - un toucher sur la jauge ne coupe plus le son, il faut un appui long ;
  - − et + se répètent en maintenant le doigt.
- La barre de lecture ne bouge qu'en glissant : un toucher ne déplace plus la lecture.
- Clavier :
  - champ en bas, à portée du pouce, ouvert automatiquement ;
  - pas de correction automatique ;
  - ↵ envoie Entrée et vide le champ ; ⌫ efface aussi dans le champ ;
  - touches F1 à F12 repliées.
- Moins d'éblouissement : plus de bouton blanc ni de dégradés décoratifs, des aplats sombres.

### Ajouté

- Les boutons de volume du téléphone règlent le volume de la TV ou du PC piloté, appui maintenu compris.
- L'écran reste allumé tant que la télécommande est affichée.
- Bandeau « Hors ligne » qui donne la raison (appareil injoignable, code refusé, connexion perdue), avec un bouton Réessayer.
- Reconnexion immédiate au retour dans l'application et au changement de réseau. Plus de connexion ni de sondage en arrière-plan.
- Protocole 6 (agent et application) :
  - l'agent répond aux pings, ce qui fait détecter une connexion morte en quelques secondes ;
  - le code d'accès des pages HTTP passe en en-tête, plus dans l'URL.
  Les agents et applications plus anciens restent compatibles.

### Sécurité

- Application :
  - les codes d'accès sont exclus de la sauvegarde Google et du transfert vers un nouveau téléphone ;
  - ils n'apparaissent plus dans les journaux ;
  - un nouvel appareil n'a plus de code par défaut.
- Agent :
  - n'accepte que le réseau local, Tailscale et la machine elle-même (`allowed_networks` dans `config.json`) ;
  - délai croissant après chaque code faux ;
  - délais d'attente sur les connexions et 32 connexions au plus ;
  - `config.json` remis en lecture seule pour son propriétaire à chaque démarrage (Linux).
- Raspberry Pi :
  - `install.sh` ajoute une règle sudoers limitée à `systemctl reboot` et `poweroff` ;
  - les dépendances Python sont installées aux versions figées de `requirements.txt`.

### Corrigé

- La répétition d'une direction maintenue, l'appui long du pavé tactile (saisie) et la coupure du son par appui long ne se déclenchaient pas toujours : les micro-mouvements du doigt retardaient le minuteur.
- Un relevé d'état parti avant un changement de volume ne le fait plus revenir en arrière.

## v1.10.2 — 12 novembre 2026

### Corrigé

- Bouton OK de la croix directionnelle à la bonne taille : il ne masque plus les flèches et correspond à sa zone de toucher.
- Un défilement de la page qui commence sur la jauge de volume ne coupe plus le son ; sur la barre de lecture, il ne déplace plus la lecture.
- Depuis l'aperçu d'écran ouvert en mode RaspyTV, Retour ramène à la télécommande.
- La feuille « Sortie audio » s'ouvre en entier et ne passe plus sous la barre de navigation.
- Onglet « Télécommande » lisible en entier.

### Modifié

- RaspyTV est détecté dès le lancement, sans passer par l'écran classique ; nouvel essai rapide si la première requête échoue.
- Flèches du clavier en icônes.
- README refait, avec des captures de chaque écran.

## v1.10.1 — 12 novembre 2026

### Modifié

- Croix directionnelle du mode RaspyTV épurée : disque plat, bouton OK sobre, flèches discrètes.

## v1.10 — 11 novembre 2026

### Ajouté

- Mode RaspyTV, activé tout seul quand l'app se connecte à un Raspberry Pi qui fait tourner RaspyTV :
  - croix directionnelle avec bouton OK, répétition quand une direction reste appuyée, retour haptique ;
  - Retour, Accueil, barre latérale, Options (△), Panneau (PS) et Réglages de RaspyTV ;
  - lecture en cours avec jaquette, barre de lecture déplaçable, précédent, lecture/pause et suivant ;
  - volume réglé par RaspyTV (l'indicateur s'affiche sur la TV), jauge à glisser, toucher pour couper le son ;
  - choix de la sortie audio, dont la connexion d'un casque Bluetooth jumelé ;
  - applications RaspyTV à leurs couleurs et jeux Moonlight avec leur jaquette ;
  - batterie de la manette DualShock 4 ;
  - redémarrage et extinction du Pi, avec confirmation en deux temps ;
  - onglets Télécommande, Souris et Clavier.
- Agent Raspberry Pi en protocole 5 : commandes `tv`, `tv_media`, `tv_volume`, `system_power` et pages `/tv-state.json`, `/tv-art`, `/app-icon`.
- Service `telecomhand-gamepad` : la manette DualShock 4 comme télécommande (voir LISEZ-MOI du Raspberry Pi).
- Confirmation avant de supprimer un appareil ; code d'accès masquable.

### Modifié

- Interface plus chaleureuse : fond encre, cartes arrondies, icônes Material arrondies, logos en couleur.
- Pavé tactile dans une carte, avec un rappel des gestes.
- En-tête avec le logo du système et un point d'état coloré.

## v1.9 — 5 novembre 2026

### Ajouté

- Rail de défilement à côté du pavé tactile : lent près du centre, rapide en bout de course, retour automatique au relâchement.
- Traînée du doigt en ruban lissé, qui s'affine et s'estompe progressivement.
- Modification d'un appareil existant, dont son code d'accès.

### Modifié

- Interface noir et blanc épurée ; la page principale ne garde que le pavé, le rail et quatre boutons.
- Boutons d'action aux couleurs bleu, rouge, vert et rose.
- Volume, lecture, aperçu d'écran et raccourcis regroupés dans « Plus ».
- Icône de l'agent Windows (zone de notification et exécutables) et icône de l'app alignées sur le logo de l'APK.

### Retiré

- Thèmes de couleur et leurs images.

## v1.7 — 25 septembre 2026

### Ajouté

- Thèmes Noir et Blanc, en complément de Classique, CP2077, Tron, Matrix et des thèmes pastel.
- Logos transparents réels pour Windows, Linux et les applications du Stream Deck.
- Lanceur d’applications sur Windows et RaspyTV.
- Carte média : lecture/pause, précédent, suivant et métadonnées de lecture.
- Grille de jeux Moonlight sur RaspyTV avec jaquettes récupérées à la demande.
- Endpoint `/game-image` protégé par le code d’accès de l’agent.

### Amélioré

- Interface plate : bordures fines, fond uni et suppression des effets glassmorphism.
- Remplacement des emojis par des icônes cohérentes.
- Lisibilité du thème blanc grâce à des couleurs de contenu adaptées.
- Fiabilité du clavier distant et de la touche Effacer.
- Service Raspberry Pi démarré automatiquement, compatible Wayland.
- Raccourcis Windows, verrouillage de session et lancement automatique de l’agent Windows.

### Compatibilité

- Android : APK v1.7
- Windows : agent x64 v1.7
- Raspberry Pi / Linux : agent v1.7
- Protocole de commande : v4

## v1.6 et antérieures

Consultez les releases GitHub pour l’historique précédent.
