# Guide de déploiement — Place de marché

Ce guide sert à installer l'application **hors du poste de développement** :
la base MySQL tourne sur **une autre machine** (dans Docker), l'application est livrée en **un seul jar**.

## 1. Le schéma

```
Poste utilisateur                         Machine serveur (PC du binôme, serveur de l'école ou VPS)
┌──────────────────────────┐   réseau    ┌──────────────────────────────────────┐
│ java -jar                │ ──────────▶ │ Docker : conteneur « marche-mysql »  │
│   place-de-marche.jar    │  port 3310  │   base marche + données de test      │
│ config.properties (à côté)│             │   utilisateur marche_app (limité)    │
└──────────────────────────┘             └──────────────────────────────────────┘
```

## 2. Ce qu'il faut installer

| Sur quelle machine | Logiciel |
|---|---|
| Machine serveur | Docker Desktop (Windows) ou Docker (Linux / VPS) |
| Poste utilisateur | Java 17 ou plus |
| Poste qui fabrique le jar | Java 17, Maven, Git Bash (sous Windows) |

## 3. Préparer les mots de passe

Dans le dossier `deploiement/` :

1. Copier `reglages.exemple.conf` en `reglages.conf`.
2. Changer `MYSQL_ROOT_PASSWORD` et `MARCHE_APP_PASSWORD`.
3. Mettre dans `DB_HOTE` l'adresse IP de la machine serveur (`ipconfig` sous Windows pour la trouver).

`reglages.conf` n'est jamais envoyé sur GitHub (il est dans `.gitignore`).

## 4. Déployer

Ouvrir **Git Bash** dans le dossier du projet.

**Sur la machine serveur** (crée la base et charge les données) :

```bash
./deploiement/deployer.sh serveur
```

**Sur le poste utilisateur** (fabrique le jar, écrit la configuration, lance l'application) :

```bash
./deploiement/deployer.sh client
```

**Tout sur la même machine** (pour une démonstration rapide) :

```bash
./deploiement/deployer.sh tout
```

## 5. Ce que fait le script

| Étape | Commande | Résultat |
|---|---|---|
| 1 | `docker compose up -d` | MySQL démarre dans un conteneur |
| 2 | (au 1er démarrage) `base_marche.sql` | base `marche` + tables + données de test |
| 2 | (au 1er démarrage) `utilisateur_app.sh` | utilisateur `marche_app` aux droits limités |
| 3 | `mvn -DskipTests package` | `target/place-de-marche.jar` (code + JavaFX + pilote MySQL) |
| 4 | écrit `livraison/config.properties` | adresse du serveur, utilisateur, mot de passe |
| 5 | `java -jar place-de-marche.jar` | l'application s'ouvre |

## 6. Les choix de sécurité

- L'application **ne se connecte pas en root** : elle utilise `marche_app`.
- `marche_app` a seulement `SELECT, INSERT, UPDATE, DELETE` sur la base `marche`.
  Il ne peut ni créer ni supprimer de table, ni voir les autres bases.
- La configuration est **à côté du jar**, pas dedans : on change de serveur sans refaire le jar,
  et aucun mot de passe n'est enfermé dans le jar.

## 7. Livrer à quelqu'un

Donner le dossier `livraison/` (2 fichiers) :

```
livraison/
├── place-de-marche.jar
└── config.properties
```

Lancer : double-clic sur le jar, ou `java -jar place-de-marche.jar` dans ce dossier.

**Option : installateur Windows avec jpackage** (fourni avec le JDK) :

```bash
jpackage --input livraison --main-jar place-de-marche.jar --name PlaceDeMarche --type app-image
```

Résultat : un dossier `PlaceDeMarche/` avec `PlaceDeMarche.exe` (Java inclus).
Copier `config.properties` à côté de l'exe.

## 8. Comptes pour la démonstration

Mot de passe : **passer123**

| E-mail | Rôle |
|---|---|
| admin@marche.sn | Administrateur |
| awa@marche.sn | Vendeur |
| modou@marche.sn | Vendeur |
| fatou@marche.sn | Client |

## 9. En cas de problème

| Problème | Solution |
|---|---|
| `Communications link failure` | Le serveur n'est pas joignable : vérifier `DB_HOTE`, que Docker tourne, et le pare-feu (port 3310) |
| `Access denied for user 'marche_app'` | Le mot de passe de `config.properties` ne correspond pas à `reglages.conf` |
| Repartir d'une base neuve | `docker compose -f deploiement/docker-compose.yml down -v` puis `./deploiement/deployer.sh serveur` |
| Voir ce que fait MySQL | `docker logs marche-mysql` |
