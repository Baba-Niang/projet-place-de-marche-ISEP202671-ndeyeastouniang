-- ==================================================================
--  PROJET : Place de marché multi-vendeurs
--  Fichier : base_marche.sql — base de données complète (MySQL 8)
--  ISEP Amadou Trawaré de Diamniadio — Projet Java en binôme
--
--  Ce fichier contient deux parties :
--    PARTIE 1 — Création des tables (la structure)
--    PARTIE 2 — Données de test
-- ==================================================================


-- ==================================================================
--  PARTIE 1 — CRÉATION DES TABLES
-- ==================================================================
--
--  Comment on passe du diagramme de classes aux tables :
--    • une classe          → une table
--    • un attribut         → une colonne
--    • l'identifiant (id)  → la clé primaire (PRIMARY KEY)
--    • un lien 1 — *       → une clé étrangère (FOREIGN KEY) côté *
--    • un lien * — *       → une table au milieu (ex. offre)
--    • une énumération     → une colonne ENUM('...')
--    • une composition     → ON DELETE CASCADE (on supprime le tout,
--                            les parties sont supprimées avec lui)
--
--  Les tables sont créées dans l'ordre « parents d'abord » :
--  une table ne peut pas pointer vers une table qui n'existe pas encore.
-- ------------------------------------------------------------------

DROP DATABASE IF EXISTS marche;
CREATE DATABASE marche CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE marche;


-- ------------------------------------------------------------------
--  Module A — Les comptes et les boutiques
-- ------------------------------------------------------------------

-- Une personne qui a un compte : client, vendeur ou administrateur.
-- Le mot de passe n'est jamais stocké en clair : on garde son
-- empreinte (hachage PBKDF2) et le sel utilisé (règle RG-15).
CREATE TABLE utilisateur (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    nom                 VARCHAR(100)  NOT NULL,
    email               VARCHAR(150)  NOT NULL UNIQUE,
    mot_de_passe_hache  VARCHAR(255)  NOT NULL,
    sel                 VARCHAR(64)   NOT NULL,
    telephone           VARCHAR(30),
    role                ENUM('CLIENT','VENDEUR','ADMIN') NOT NULL DEFAULT 'CLIENT',
    date_inscription    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

-- Les adresses de livraison d'un client (une seule par défaut).
-- Si on supprime le client, ses adresses partent avec lui.
CREATE TABLE adresse (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    utilisateur_id  BIGINT        NOT NULL,
    libelle         VARCHAR(50)   NOT NULL,          -- ex. « Maison », « Bureau »
    rue             VARCHAR(200)  NOT NULL,
    ville           VARCHAR(100)  NOT NULL,
    telephone       VARCHAR(30),
    par_defaut      BOOLEAN       NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE
);

-- La vitrine d'un vendeur. Un utilisateur a au plus une boutique.
-- Seule une boutique VALIDEE peut publier des offres (RG-01).
-- taux_commission vide (NULL) = pas de taux propre au vendeur (RG-08).
CREATE TABLE boutique (
    id                       BIGINT        NOT NULL AUTO_INCREMENT,
    utilisateur_id           BIGINT        NOT NULL UNIQUE,
    nom                      VARCHAR(100)  NOT NULL,
    description              TEXT,
    coordonnees_reversement  VARCHAR(200)  NOT NULL,   -- ex. numéro Wave / Orange Money
    statut                   ENUM('EN_ATTENTE','VALIDEE','SUSPENDUE') NOT NULL DEFAULT 'EN_ATTENTE',
    taux_commission          DECIMAL(5,4),             -- 0.0800 = 8 %
    date_creation            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id)
);


-- ------------------------------------------------------------------
--  Module B — Le catalogue
-- ------------------------------------------------------------------

-- Un arbre de catégories : « Téléphones » a pour parent « Électronique ».
-- C'est une table qui pointe vers elle-même (auto-association).
CREATE TABLE categorie (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    nom              VARCHAR(100)  NOT NULL,
    parent_id        BIGINT,                           -- NULL = catégorie de premier niveau
    taux_commission  DECIMAL(5,4),                     -- NULL = taux par défaut de la plateforme
    PRIMARY KEY (id),
    FOREIGN KEY (parent_id) REFERENCES categorie(id)
);

-- La fiche d'un produit, partagée par tous les vendeurs.
-- Elle ne contient ni prix ni stock : ceux-ci sont dans l'offre.
CREATE TABLE produit (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    categorie_id   BIGINT        NOT NULL,
    nom            VARCHAR(200)  NOT NULL,
    description    TEXT,
    marque         VARCHAR(100),
    date_creation  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (categorie_id) REFERENCES categorie(id),
    FULLTEXT (nom, description)                        -- recherche par mots (EF-09)
);

-- Les caractéristiques d'un produit : Couleur = Noir, Taille = M…
CREATE TABLE attribut_produit (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    produit_id  BIGINT        NOT NULL,
    nom         VARCHAR(50)   NOT NULL,
    valeur      VARCHAR(100)  NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (produit_id) REFERENCES produit(id) ON DELETE CASCADE
);

-- L'offre : « telle boutique vend tel produit, à tel prix ».
-- C'est la table au milieu de la relation Produit * — * Boutique.
-- Elle porte les informations du couple : prix, stock, état.
--   stock disponible = stock_physique − stock_reserve   (RG-03)
--   version sert à empêcher deux ventes de la dernière unité (RG-07)
CREATE TABLE offre (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    produit_id      BIGINT         NOT NULL,
    boutique_id     BIGINT         NOT NULL,
    prix            DECIMAL(12,2)  NOT NULL,
    stock_physique  INT            NOT NULL DEFAULT 0,
    stock_reserve   INT            NOT NULL DEFAULT 0,
    seuil_alerte    INT            NOT NULL DEFAULT 5,
    etat            ENUM('NEUF','OCCASION') NOT NULL DEFAULT 'NEUF',
    active          BOOLEAN        NOT NULL DEFAULT TRUE,
    version         INT            NOT NULL DEFAULT 0,
    date_creation   DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE (boutique_id, produit_id, etat),           -- une seule offre par produit et par état (RG-02)
    CHECK (prix > 0),
    CHECK (stock_reserve >= 0 AND stock_physique >= stock_reserve),   -- jamais de stock négatif
    FOREIGN KEY (produit_id)  REFERENCES produit(id),
    FOREIGN KEY (boutique_id) REFERENCES boutique(id)
);


-- ------------------------------------------------------------------
--  Module D — Les mouvements de stock
-- ------------------------------------------------------------------

-- L'historique de chaque offre : entrée, sortie, réservation… (EF-13)
CREATE TABLE mouvement_stock (
    id        BIGINT    NOT NULL AUTO_INCREMENT,
    offre_id  BIGINT    NOT NULL,
    type      ENUM('ENTREE','SORTIE','RESERVATION','LIBERATION','AJUSTEMENT') NOT NULL,
    quantite  INT       NOT NULL,
    date      DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    motif     VARCHAR(200),
    PRIMARY KEY (id),
    FOREIGN KEY (offre_id) REFERENCES offre(id)
);


-- ------------------------------------------------------------------
--  Module E — Le panier et les commandes
-- ------------------------------------------------------------------

-- Chaque client a un seul panier.
CREATE TABLE panier (
    id              BIGINT  NOT NULL AUTO_INCREMENT,
    utilisateur_id  BIGINT  NOT NULL UNIQUE,
    PRIMARY KEY (id),
    FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE
);

-- Une offre mise dans le panier, avec la quantité voulue.
CREATE TABLE ligne_panier (
    id         BIGINT  NOT NULL AUTO_INCREMENT,
    panier_id  BIGINT  NOT NULL,
    offre_id   BIGINT  NOT NULL,
    quantite   INT     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE (panier_id, offre_id),                     -- une offre n'apparaît qu'une fois dans le panier
    CHECK (quantite > 0),
    FOREIGN KEY (panier_id) REFERENCES panier(id) ON DELETE CASCADE,
    FOREIGN KEY (offre_id)  REFERENCES offre(id)
);

-- L'achat global du client : un seul paiement pour plusieurs vendeurs.
-- Non payée après 15 minutes, elle passe à EXPIREE (RG-06).
CREATE TABLE commande (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    numero         VARCHAR(30)  NOT NULL UNIQUE,      -- ex. CMD-2026-000001, imprimé sur la facture
    client_id      BIGINT       NOT NULL,
    adresse_id     BIGINT       NOT NULL,
    date_creation  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    statut         ENUM('EN_ATTENTE_PAIEMENT','PAYEE','EXPIREE','ANNULEE','LIVREE')
                   NOT NULL DEFAULT 'EN_ATTENTE_PAIEMENT',
    PRIMARY KEY (id),
    FOREIGN KEY (client_id)  REFERENCES utilisateur(id),
    FOREIGN KEY (adresse_id) REFERENCES adresse(id)
);

-- La part d'un vendeur dans une commande : une sous-commande par vendeur.
-- Ordre des statuts : EN_ATTENTE → PAYEE → EN_PREPARATION → EXPEDIEE → LIVREE (RG-13)
CREATE TABLE sous_commande (
    id           BIGINT  NOT NULL AUTO_INCREMENT,
    commande_id  BIGINT  NOT NULL,
    boutique_id  BIGINT  NOT NULL,
    statut       ENUM('EN_ATTENTE','PAYEE','EN_PREPARATION','EXPEDIEE','LIVREE','ANNULEE')
                 NOT NULL DEFAULT 'EN_ATTENTE',
    PRIMARY KEY (id),
    UNIQUE (commande_id, boutique_id),                -- un vendeur = une seule part par commande
    FOREIGN KEY (commande_id) REFERENCES commande(id) ON DELETE CASCADE,
    FOREIGN KEY (boutique_id) REFERENCES boutique(id)
);

-- Une offre achetée dans une sous-commande.
-- Le prix et le taux de commission sont RECOPIÉS au moment de l'achat :
-- si le vendeur change son prix demain, la commande ne bouge pas (RG-05).
--   commission = prix_unitaire × quantite × taux_commission   (RG-09)
CREATE TABLE ligne_commande (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    sous_commande_id  BIGINT         NOT NULL,
    offre_id          BIGINT         NOT NULL,
    quantite          INT            NOT NULL,
    prix_unitaire     DECIMAL(12,2)  NOT NULL,
    taux_commission   DECIMAL(5,4)   NOT NULL,
    PRIMARY KEY (id),
    CHECK (quantite > 0),
    FOREIGN KEY (sous_commande_id) REFERENCES sous_commande(id) ON DELETE CASCADE,
    FOREIGN KEY (offre_id)         REFERENCES offre(id)
);


-- ------------------------------------------------------------------
--  Module F — Le paiement
-- ------------------------------------------------------------------

-- Une transaction envoyée par la passerelle (ou le simulateur).
-- transaction_id est UNIQUE : si la même confirmation arrive deux fois,
-- MySQL refuse la deuxième, donc le paiement ne compte qu'une fois (RG-10).
CREATE TABLE paiement (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    commande_id     BIGINT         NOT NULL,
    transaction_id  VARCHAR(100)   NOT NULL UNIQUE,
    montant         DECIMAL(12,2)  NOT NULL,
    statut          ENUM('EN_ATTENTE','REUSSI','ECHOUE','REMBOURSE') NOT NULL DEFAULT 'EN_ATTENTE',
    date            DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (commande_id) REFERENCES commande(id)
);


-- ------------------------------------------------------------------
--  Module G — La livraison, le suivi et les avis
-- ------------------------------------------------------------------

-- Le colis d'une sous-commande (au plus un colis par sous-commande).
CREATE TABLE expedition (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    sous_commande_id  BIGINT        NOT NULL UNIQUE,
    transporteur      VARCHAR(100)  NOT NULL,
    numero_suivi      VARCHAR(100)  NOT NULL,
    date_creation     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (sous_commande_id) REFERENCES sous_commande(id)
);

-- Les étapes du colis, avec leur date et leur heure.
CREATE TABLE evenement_suivi (
    id             BIGINT    NOT NULL AUTO_INCREMENT,
    expedition_id  BIGINT    NOT NULL,
    statut         ENUM('PREPAREE','EXPEDIEE','EN_TRANSIT','LIVREE','ECHEC') NOT NULL,
    date           DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    commentaire    VARCHAR(200),
    PRIMARY KEY (id),
    FOREIGN KEY (expedition_id) REFERENCES expedition(id) ON DELETE CASCADE
);

-- L'avis d'un client sur un article reçu : une seule fois par ligne (RG-14).
CREATE TABLE avis (
    id                 BIGINT    NOT NULL AUTO_INCREMENT,
    ligne_commande_id  BIGINT    NOT NULL UNIQUE,
    client_id          BIGINT    NOT NULL,
    note               TINYINT   NOT NULL,
    commentaire        TEXT,
    date               DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CHECK (note BETWEEN 1 AND 5),
    FOREIGN KEY (ligne_commande_id) REFERENCES ligne_commande(id),
    FOREIGN KEY (client_id)         REFERENCES utilisateur(id)
);


-- ==================================================================
--  PARTIE 2 — DONNÉES DE TEST
-- ==================================================================
--
--  Une petite place de marché pour essayer l'application :
--    • 1 administrateur, 2 vendeuses/vendeurs, 1 cliente
--    • 2 boutiques validées
--    • 3 produits et 4 offres (le Tecno est vendu par les 2 boutiques)
--
--  Comptes de test — mot de passe identique pour tous : passer123
--    admin@marche.sn   (ADMIN)
--    awa@marche.sn     (VENDEUR — Boutique Awa)
--    modou@marche.sn   (VENDEUR — Boutique Modou)
--    fatou@marche.sn   (CLIENT)
--
--  Format du mot de passe haché : PBKDF2WithHmacSHA256,
--  65 536 itérations, clé de 256 bits, sel de 16 octets,
--  sel et empreinte encodés en Base64.
--  (La classe Java qui vérifie les mots de passe devra utiliser
--  exactement ces paramètres.)
--
--  Ordre d'insertion : toujours les parents avant les enfants.
-- ------------------------------------------------------------------

-- 1. Les utilisateurs (ids 1 à 4)
INSERT INTO utilisateur (nom, email, mot_de_passe_hache, sel, telephone, role) VALUES
('Administrateur', 'admin@marche.sn', '2pqEomd8A3csW7mJbHiMFVmCCPtcY6FjKbZ7PlsJPEk=', 'fscJJ1bIoTlAKpffDbSMQw==', '770000000', 'ADMIN'),
('Awa Diop',       'awa@marche.sn',   '9T6ciwh7z/rGVuTtEYCASr39gxNvutvT6+92UKsC5Yw=', 'GnaIAlB199M6tsjJ/ZLfWw==', '771111111', 'VENDEUR'),
('Modou Fall',     'modou@marche.sn', 'ZzUrf8aUV7stHr0mv7k2GwpP0iMX9qwr94wUKWgTJ6M=', 'P3jAHCdJY2w1cVwIKD0OjQ==', '772222222', 'VENDEUR'),
('Fatou Ndiaye',   'fatou@marche.sn', 'm4aXiS/ruIFDsymLjVQe5P6MNiwdYoOz+b9cfuUrS5Q=', 'h1T3TgBDc3kt9UhzccfJ7w==', '773333333', 'CLIENT');

-- 2. L'adresse de livraison de Fatou (id 1)
INSERT INTO adresse (utilisateur_id, libelle, rue, ville, telephone, par_defaut) VALUES
(4, 'Maison', 'Cité ISEP, villa 12', 'Diamniadio', '773333333', TRUE);

-- 3. Les boutiques, déjà validées par l'administrateur (ids 1 et 2)
--    Modou a négocié un taux de commission de 8 % ; Awa suit le taux normal.
INSERT INTO boutique (utilisateur_id, nom, description, coordonnees_reversement, statut, taux_commission) VALUES
(2, 'Boutique Awa',   'Téléphones et vêtements à petits prix', 'Wave 771111111',         'VALIDEE', NULL),
(3, 'Boutique Modou', 'Électronique et maroquinerie',          'Orange Money 772222222', 'VALIDEE', 0.0800);

-- 4. Les catégories (ids 1 à 5) : 2 catégories principales et 3 sous-catégories
--    La catégorie « Téléphones » a un taux de commission de 5 %.
INSERT INTO categorie (nom, parent_id, taux_commission) VALUES
('Électronique', NULL, NULL),     -- id 1
('Mode',         NULL, NULL),     -- id 2
('Téléphones',   1,    0.0500),   -- id 3, sous-catégorie d'Électronique
('Vêtements',    2,    NULL),     -- id 4, sous-catégorie de Mode
('Sacs',         2,    NULL);     -- id 5, sous-catégorie de Mode

-- 5. Les produits (ids 1 à 3)
INSERT INTO produit (categorie_id, nom, description, marque) VALUES
(3, 'Tecno Spark 20',     'Smartphone 6,6 pouces, 128 Go, double SIM',   'Tecno'),
(4, 'T-shirt en coton',   'T-shirt col rond, 100 % coton',               'Made in Sénégal'),
(5, 'Sac à main en cuir', 'Sac en cuir véritable, fabrication artisanale', 'Artisan de Thiès');

-- 6. Les caractéristiques des produits
INSERT INTO attribut_produit (produit_id, nom, valeur) VALUES
(1, 'Couleur', 'Noir'),
(1, 'Stockage', '128 Go'),
(2, 'Couleur', 'Blanc'),
(2, 'Taille', 'M'),
(3, 'Couleur', 'Marron'),
(3, 'Matière', 'Cuir');

-- 7. Les offres (ids 1 à 4)
--    Le même Tecno (produit 1) est vendu par les deux boutiques, à deux prix différents.
INSERT INTO offre (produit_id, boutique_id, prix, stock_physique, seuil_alerte, etat) VALUES
(1, 1, 85000.00, 12, 3, 'NEUF'),   -- id 1 : Tecno chez Awa
(1, 2, 82000.00,  3, 2, 'NEUF'),   -- id 2 : Tecno chez Modou
(2, 1,  5000.00, 40, 5, 'NEUF'),   -- id 3 : T-shirt chez Awa
(3, 2, 15000.00,  4, 2, 'NEUF');   -- id 4 : Sac chez Modou

-- 8. L'historique : chaque stock de départ est une ENTREE
INSERT INTO mouvement_stock (offre_id, type, quantite, motif) VALUES
(1, 'ENTREE', 12, 'Stock initial'),
(2, 'ENTREE',  3, 'Stock initial'),
(3, 'ENTREE', 40, 'Stock initial'),
(4, 'ENTREE',  4, 'Stock initial');

-- 9. Le panier de Fatou (vide pour l'instant)
INSERT INTO panier (utilisateur_id) VALUES (4);

-- Les commandes, paiements et expéditions ne sont pas pré-remplis :
-- ils seront créés en direct pendant la démonstration.

-- ==================================================================
--  Vérification rapide : chaque ligne doit afficher un nombre
-- ==================================================================
SELECT 'utilisateurs' AS table_verifiee, COUNT(*) AS nombre FROM utilisateur
UNION ALL SELECT 'boutiques', COUNT(*) FROM boutique
UNION ALL SELECT 'produits',  COUNT(*) FROM produit
UNION ALL SELECT 'offres',    COUNT(*) FROM offre;
