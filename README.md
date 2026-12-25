# Place de marché multi-vendeurs

Projet de programmation orientée objet en Java — ISEP Amadou Trawaré de Diamniadio, filière Développement Back-End.

Réalisé en binôme par **Baba Niang** et **Ndèye Astou Niang**.

**Télécharger l'application :** [dernière version](https://github.com/Baba-Niang/projet-place-de-marche-ISEP202671-ndeyeastouniang/releases/latest)

---

## 1. Contexte

Au Sénégal, beaucoup de commerçants vendent seuls, chacun de son côté.
Une place de marché réunit plusieurs vendeurs sur une seule plateforme :
le client trouve tous les produits au même endroit, et la plateforme se rémunère par une commission sur chaque vente.

## 2. Problème à résoudre

- Un même produit peut être vendu par plusieurs vendeurs, à des prix différents.
- Une commande peut contenir des articles de plusieurs vendeurs : chacun doit préparer et expédier sa part.
- Plusieurs clients peuvent acheter le dernier article en même temps : le stock ne doit jamais devenir négatif.
- La plateforme doit calculer sa commission et ce qu'elle doit reverser à chaque vendeur.

## 3. Fonctionnalités

| Rôle | Ce qu'il peut faire |
|---|---|
| **Client** | rechercher un produit (catégories, filtres, tri), comparer les prix des vendeurs, gérer son panier, commander, payer, suivre ses commandes, laisser un avis |
| **Vendeur** | créer un produit avec sa photo, publier ses offres, gérer son stock, préparer et expédier ses sous-commandes, consulter son tableau de bord et son relevé |
| **Administrateur** | valider ou suspendre les boutiques, gérer les catégories, suivre l'activité de la plateforme |

## 4. Captures d'écran

**Connexion**

![Écran de connexion](docs/captures/connexion.png)

**Produits (client)**

![Les produits](docs/captures/catalogue-client.png)

**Fiche produit : les prix de chaque vendeur**

![Fiche produit](docs/captures/fiche-produit.png)

**Panier**

![Le panier](docs/captures/panier.png)

**Mes commandes (client) : un colis par vendeur**

![Les commandes du client](docs/captures/commandes.png)

**Tableau de bord (vendeur)**

![Tableau de bord du vendeur](docs/captures/tableau-de-bord-vendeur.png)

**Mes offres (vendeur)**

![Les offres du vendeur](docs/captures/offres-vendeur.png)

## 5. Technologies

| Outil | Version | Rôle |
|---|---|---|
| Java | 17 | langage |
| JavaFX | 21 | interface graphique |
| JDBC + MySQL Connector/J | 9.1 | accès à la base |
| MySQL | 8 | base de données |
| Maven | 3 | construction du projet |
| JUnit | 5 | tests |
| PowerDesigner | — | diagrammes UML |

## 6. Architecture

Le code est organisé en couches. Chaque couche ne parle qu'à la couche juste en dessous.

```
ui        les écrans JavaFX (ce que l'utilisateur voit)
  ↓
service   les règles de gestion (commission, stock, statuts…)
  ↓
dao       les requêtes SQL (une interface + une classe JDBC par table)
  ↓
MySQL     la base de données « marche »
```

Points importants :

- **Transactions** : une commande réserve le stock et crée ses lignes en une seule transaction ; en cas d'erreur, tout est annulé.
- **Pas de survente** : le stock est mis à jour seulement s'il est encore suffisant (verrouillage optimiste).
- **Commission** : taux de la boutique, sinon taux de la catégorie, sinon 10 % par défaut.
- **Mots de passe** : jamais gardés en clair, seulement leur empreinte (PBKDF2).
- **Erreurs métier** : une exception par type d'erreur (`StockInsuffisantException`, `AccesRefuseException`, `TransitionInterditeException`, `IntrouvableException`, `DonneeInvalideException`), toutes filles de `ServiceException` ; l'interface affiche leur message en français.
- **Performance** : pool de connexions, cache du catalogue, index SQL.

## 7. Organisation des dossiers

```
src/main/java/sn/isep/marche/
├── modele/     les classes métier (Produit, Offre, Commande…)
├── dao/        les interfaces d'accès aux données
│   └── jdbc/   leurs implémentations JDBC
├── service/    les règles de gestion
├── ui/         les écrans JavaFX
├── util/       connexion, pool, cache, configuration
└── perf/       outils de mesure de performance
src/main/resources/
├── sql/base_marche.sql          création de la base et données de test
├── sql/donnees_demo.sql         produits en plus pour la démonstration
├── images/                      photo de fond, diapos et photos des produits
├── config.properties.example    modèle de configuration
└── style.css                    couleurs de l'interface
src/test/java/                   tests JUnit
docs/                            diagrammes UML et rapports
mesures/resultats.txt            résultats des mesures de performance
```

## 8. Installation

### Avec la version téléchargée

1. Installer **Java 17** et **MySQL 8**.
2. Télécharger les 4 fichiers de la [dernière version](https://github.com/Baba-Niang/projet-place-de-marche-ISEP202671-ndeyeastouniang/releases/latest).
3. Exécuter `base_marche.sql` dans MySQL : il crée la base `marche` et les données de test.
   Puis exécuter `donnees_demo.sql` une seule fois : il ajoute 10 produits et la Boutique Khady.
4. Renommer `config.properties.example` en `config.properties`, puis y mettre son utilisateur et son mot de passe MySQL.
5. Placer `config.properties` dans le même dossier que `place-de-marche.jar`.
6. Lancer :
   ```
   java -jar place-de-marche.jar
   ```

Le `.jar` est fait pour Windows.
Les photos ajoutées par les vendeurs sont gardées dans un dossier `photos`, à côté du `.jar`.

### À partir du code source

**Prérequis :** JDK 17, Maven 3, MySQL 8.

1. Créer la base : exécuter `src/main/resources/sql/base_marche.sql` dans MySQL.
   Ce script unique contient la création des tables (schéma) puis les données de test.
   Puis exécuter `src/main/resources/sql/donnees_demo.sql` une seule fois (produits de démonstration).
2. Copier `src/main/resources/config.properties.example` en `config.properties` (même dossier) et le compléter.
3. Utiliser les commandes Maven :

| Commande | Rôle |
|---|---|
| `mvn clean compile` | compiler le projet |
| `mvn test` | lancer les tests JUnit |
| `mvn package` | fabriquer `target/place-de-marche.jar` |
| `mvn javafx:run` | lancer l'application |

### Déploiement avec la base sur une autre machine (Docker)

La base MySQL tourne dans un conteneur Docker, avec un utilisateur `marche_app` aux droits limités.
Le script `deploiement/deployer.sh` crée la base, charge les données et lance l'application.

```
./deploiement/deployer.sh serveur    # sur la machine qui héberge MySQL
./deploiement/deployer.sh client     # sur le poste qui lance l'application
```

Toutes les étapes sont dans le [guide de déploiement](docs/guide-deploiement.md).

## 9. Comptes de test

Mot de passe pour tous : `passer123`

| Compte | Rôle |
|---|---|
| admin@marche.sn | Administrateur |
| awa@marche.sn | Vendeur (Boutique Awa) |
| modou@marche.sn | Vendeur (Boutique Modou) |
| khady@marche.sn | Vendeur (Boutique Khady), après `donnees_demo.sql` |
| fatou@marche.sn | Client |

## 10. Tests

```
mvn test
```

Il y a 27 tests. Ils utilisent une base séparée, `marche_test`, recréée avant chaque test : la base `marche` n'est jamais modifiée.
Ils vérifient les 15 règles de gestion (RG-01 à RG-15 : stock, prix figé, commission, paiement, statuts, avis…), le relevé vendeur et la recherche du catalogue.

## 11. Performance

Mesure réalisée avec 100 utilisateurs simultanés pendant 5 minutes, sur une base de 50 000 offres
(70 % de recherches, 20 % de fiches produit, 10 % de commandes).

| | Sans optimisation | Avec optimisation |
|---|---|---|
| Débit | 4,7 opérations/s | **50 opérations/s** |
| Recherche (p95) | 66,5 s | **8,5 s** |
| Survente | 0 | **0** |
| Dernière page de 50 000 offres | 508 ms (LIMIT/OFFSET) | **1 ms** (curseur) |

Optimisations appliquées : pool de connexions, cache (catégories, fiches produit, pages de recherche), index SQL, pagination par curseur.
Le détail de chaque campagne est dans `mesures/resultats.txt`.

## 12. Répartition du travail

Le travail a été fait sur GitHub : chaque membre sur sa branche, fusionnée par pull request.

| Membre | Travail réalisé |
|---|---|
| **Baba Niang** | initialisation du projet Maven, script de la base MySQL, connexion et pool, classes du modèle (utilisateurs, adresse), couche DAO JDBC, services et règles de gestion, tests, écrans JavaFX et impression, cache et mesures de performance, déploiement |
| **Ndèye Astou Niang** | diagrammes UML (cas d'utilisation, classes), énumérations et classes du modèle (commande, paiement, livraison), simulateurs de la passerelle de paiement et du transporteur, rapport de conception, rapport final |

## 13. Documents

- `docs/diagramme-classes.png` : diagramme de classes
- `docs/cas-utilisation-client.png` et `docs/cas-utilisation-vendeur.png` : cas d'utilisation
- `docs/Rapport du projet - Place de marché multi-vendeurs.docx` : rapport du projet
- `docs/Rapport_Conception_Marketplace_UML_SQL.docx` : rapport de conception

## 14. Crédits photos

Les photos des produits sont des images d'exemple, prises dans trois dépôts publics :

- [Online Boutique](https://github.com/GoogleCloudPlatform/microservices-demo) (licence Apache 2.0) : montre, lunettes, mocassins, tasse, sèche-cheveux
- [Magento 2 Sample Data](https://github.com/magento/magento2-sample-data) (licence OSL 3.0) : sacs
- [Clothing Dataset](https://github.com/alexeygrigorev/clothing-dataset-small) (utilisation libre) : t-shirt, robe, chemise, casquette
