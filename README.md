# FallenKingdoms (Paper 1.21.11)

Plugin Fallen Kingdoms : 4 royaumes (rouge, bleu, vert, jaune), chacun défend un cœur.
Le dernier royaume debout gagne.

## Compiler avec GitHub
1. Créer un dépôt GitHub et y envoyer tout ce dossier.
2. Onglet **Actions** > workflow **Build** > attendre le ✔ vert.
3. Télécharger l'artefact **FallenKingdoms** (contient `FallenKingdoms.jar`).
4. Mettre le .jar dans le dossier `plugins/` du serveur Paper 1.21.11 et redémarrer.

## Mise en place
/fk setbase <royaume>   (placez-vous au centre de la base)
/fk setheart <royaume>  (regardez le bloc qui sera le cœur)
/fk random              (ou /fk join <royaume>)
/fk start

## Modes
- **FK Normal** : sans cœur, avec **salle des coffres**. Jours de 20 min, PvP jour 2, Nether jour 3, assauts jour 5, End jour 7.
  Un royaume tombe quand tous les coffres de sa salle sont détruits (par un ennemi, pendant les assauts).
  Mise en place : `/fk addchest <royaume>` en regardant chaque coffre (les coffres collés sont ajoutés ensemble).
- **FK Rapide** : avec cœur (`/fk setheart`). Jours de 5 min, PvP jour 2, Nether jour 3, assauts jour 4, End jour 5.
/fk mode <normal|rapide>  ou  /fk start rapide
Tout est modifiable dans plugins/FallenKingdoms/config.yml

## Map (500 x 500)
1. Mettre le dossier de la map (ex. `andhora_violette`) à la racine du serveur, à côté de `world`.
2. Vérifier `map.world` et `map.size` dans config.yml (500 = zone de 500 x 500 blocs).
3. En jeu : `/fk map tp`, aller au centre de la map, `/fk map center`.
4. Poser les bases et coffres/cœurs DANS ce monde (`/fk setbase`, `/fk addchest`...).
La bordure est appliquée au démarrage du serveur et à chaque `/fk start`.

## Générer la map 500 x 500 (aucun téléchargement)
`/fk map generate` crée le monde `map.world` (s'il n'existe pas déjà) avec :
- terrain à collines, lacs, plages, arbres chêne + cerisiers roses, fleurs violettes, minerais (pas de grottes) ;
- 4 châteaux aux coins (rouge, bleu, vert, jaune) avec salle des coffres souterraine (10 coffres), cœur et spawn ;
- une arène centrale violette et des chemins reliant les châteaux ;
- la bordure 500 x 500 appliquée automatiquement.
Tout est enregistré : il reste `/fk random` puis `/fk start`.

## Utiliser une map existante (ex. Fallen Kingdoms IX)
Dossier de la map à la racine du serveur, `map.world` = nom du dossier, `map.size` adapté à sa taille,
puis `/fk map tp`, `/fk map center`, et poser bases/coffres/cœurs avec les commandes /fk.

## Portail depuis le spawn du FFA vers la map FK (même serveur)
1. Se placer 4 blocs devant l'endroit voulu, face à lui, puis `/fk portal set`.
   (7x7 blocs sont dégagés et remplacés : choisir un endroit libre.)
2. Marcher dans le portail : téléportation immédiate au spawn de la map FK.
3. `/fk hub` ramène au spawn du FFA. `/fk portal remove` retire le portail.
Les règles FK (PvP, scoreboard, Nether/End) ne s'appliquent que dans le monde `map.world`,
le FFA n'est donc pas impacté. Pas de portail pendant une partie FK en cours (sauf admins).

## Bases "vrai FK" : zones 25 x 25 (sans château) ou château + cœur
- `/fk map generate zone` (par défaut) : bases simplement délimitées (ligne de blocs de la couleur du royaume + 4 bornes),
  petit socle pour le cœur, salle des coffres souterraine scellée.
- `/fk map generate chateau` : château complet avec cœur.
- Sur une map déjà générée : `/fk map rebuild zone` (retire les châteaux) ou `/fk map rebuild chateau`.
- Protection : hors partie les bases sont verrouillées ; en partie les membres construisent chez eux.
  Un ennemi ne peut JAMAIS casser un bloc à la main dans une base : seule la **TNT** la détruit,
  et il ne peut y poser que de la TNT, à partir du jour des assauts (avant : base totalement protégée, explosions comprises).
  Le cœur et les coffres de la salle des coffres résistent aux explosions : on les détruit à la main (coffres) ou en frappant (cœur).
- La taille se règle avec `base-size` (25 par défaut) dans config.yml.

## Se téléporter sans portail du Nether
- Le portail du FFA (`/fk portal set`) n'utilise plus de portail du Nether : cadre en obsidienne qui pleure + particules.
  Si vous aviez l'ancien, faites `/fk portal remove` puis `/fk portal set`.
- `/fk spawn` téléporte n'importe quel joueur au spawn de la map FK, `/fk hub` le ramène.

## Règles inspirées des Fallen Kingdoms de Siphano
- **Victoire (mode normal)** : toute l'équipe attaquante doit se trouver dans la salle des coffres ennemie pendant
  `capture-seconds` (60 s) ; le décompte se remet à zéro si un attaquant sort/meurt ou si un défenseur vivant est dedans.
  La salle est détectée automatiquement autour des coffres enregistrés (`/fk addchest`). Les coffres ne se cassent pas
  (ni à la main, ni à la TNT) ; en assaut on peut les ouvrir pour piller.
- **Salle enterrée** : de 1 à 20 blocs sous le spawn du royaume (vérifié au `/fk start`).
- **Pose de blocs** : hors de sa base, uniquement TNT, torches, panneaux, seaux d'eau/lave (pas d'eau/lave chez l'ennemi).
  Dans une base ennemie : on ne casse rien à la main, on y pose seulement TNT (à partir des assauts), torches, panneaux.
- **Perles de l'Ender** interdites pour entrer dans une base ennemie.

## Grottes façon FK
La map générée contient un réseau de grottes (profondeur ~35 blocs) : tunnels qui relient TOUTES les bases entre elles
et à l'arène (anneau + liaisons vers le centre), grande caverne sous chaque base, petites poches naturelles,
et 8 rampes d'entrée en surface (`/fk map caves` donne leurs coordonnées).
Les grottes n'existent que dans les chunks générés APRÈS cette version : pour les avoir, supprimer le dossier de la map
(ex. `andhora_violette`) puis refaire `/fk map generate`.
