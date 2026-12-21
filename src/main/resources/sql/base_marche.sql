-- ==================================================================
--  PROJET : Place de marché multi-vendeurs
--  Fichier : base_marche.sql — base de données complète (MySQL 8)
--  ISEP Amadou Trawaré de Diamniadio — Projet Java en binôme
--
--  La base suit le diagramme de classes : Conception/diagramme-classes.moo
--
--  Partie 1 : les tables
--  Partie 2 : les données de test
-- ==================================================================


-- ==================================================================
--  PARTIE 1 — LES TABLES
-- ==================================================================
--
--  Du diagramme de classes aux tables :
--    • une classe          → une table
--    • un attribut         → une colonne
--    • id                  → la clé primaire (PRIMARY KEY)
--    • un lien 1 — *       → une clé étrangère (FOREIGN KEY) du côté *
--    • un lien * — *       → une table au milieu (ex. offre)
--    • une énumération     → une colonne ENUM('...')
--    • une composition     → ON DELETE CASCADE : on supprime le tout,
--                            les parties partent avec
--    • l'héritage Client / Vendeur / Administrateur → une seule table
--      utilisateur, avec une colonne role
--
--  Les classes de recherche (CritereRecherche, Facette...) et les
--  simulateurs (PasserelleSimulee, TransporteurSimule) ne sont pas
--  enregistrés : ils n'existent que dans le code Java.
--
--  Les tables sont créées « parents d'abord » : une table ne peut pas
--  pointer vers une table qui n'existe pas encore.
-- ------------------------------------------------------------------

-- Le fichier est en UTF-8 : on le dit à MySQL (sinon « Téléphones » devient « TÃ©lÃ©phones »)
SET NAMES utf8mb4;

DROP DATABASE IF EXISTS marche;
CREATE DATABASE marche CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE marche;


-- ------------------------------------------------------------------
--  Les réglages de la plateforme
-- ------------------------------------------------------------------

-- Classe ParametrePlateforme : le taux de commission par défaut (10 %).
-- Il sert quand ni le vendeur ni la catégorie n'ont leur propre taux (RG-08).
CREATE TABLE parametre_plateforme (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    taux_defaut  DECIMAL(5,4)  NOT NULL,              -- 0.1000 = 10 %
    PRIMARY KEY (id)
);


-- ------------------------------------------------------------------
--  Les comptes et les boutiques
-- ------------------------------------------------------------------

-- Classe Utilisateur (+ ses classes filles Client, Vendeur, Administrateur).
-- Le mot de passe n'est jamais gardé en clair : on garde son empreinte
-- (hachage PBKDF2) et le sel utilisé (RG-15).
CREATE TABLE utilisateur (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    prenom              VARCHAR(100)  NOT NULL,
    nom                 VARCHAR(100)  NOT NULL,
    email               VARCHAR(150)  NOT NULL UNIQUE,
    telephone           VARCHAR(30),
    mot_de_passe_hache  VARCHAR(255)  NOT NULL,
    sel                 VARCHAR(64)   NOT NULL,
    role                ENUM('CLIENT','VENDEUR','ADMIN') NOT NULL DEFAULT 'CLIENT',
    PRIMARY KEY (id)
);

-- Classe Adresse : les adresses de livraison d'un client.
-- Composition : si on supprime le client, ses adresses partent avec lui.
CREATE TABLE adresse (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    utilisateur_id  BIGINT        NOT NULL,
    pays            VARCHAR(100)  NOT NULL,
    ville           VARCHAR(100)  NOT NULL,
    rue             VARCHAR(200)  NOT NULL,
    par_defaut      BOOLEAN       NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE
);

-- Classe Boutique : la vitrine d'un vendeur (un vendeur a au plus une boutique).
-- Seule une boutique VALIDEE peut publier des offres (RG-01).
-- taux_commission vide (NULL) = pas de taux propre au vendeur (RG-08).
CREATE TABLE boutique (
    id                       BIGINT        NOT NULL AUTO_INCREMENT,
    vendeur_id               BIGINT        NOT NULL UNIQUE,
    nom                      VARCHAR(100)  NOT NULL,
    description              TEXT,
    type_reversement         VARCHAR(50)   NOT NULL,   -- ex. Wave, Orange Money
    coordonnees_reversement  VARCHAR(100)  NOT NULL,   -- ex. le numéro de téléphone
    statut                   ENUM('EN_ATTENTE','VALIDEE','SUSPENDUE') NOT NULL DEFAULT 'EN_ATTENTE',
    taux_commission          DECIMAL(5,4),             -- 0.0800 = 8 %
    PRIMARY KEY (id),
    FOREIGN KEY (vendeur_id) REFERENCES utilisateur(id)
);

-- Classe ReleveVendeur : ce que la boutique a gagné sur une période (EF-23).
CREATE TABLE releve_vendeur (
    id                     BIGINT         NOT NULL AUTO_INCREMENT,
    boutique_id            BIGINT         NOT NULL,
    date_debut             DATE           NOT NULL,
    date_fin               DATE           NOT NULL,
    chiffre_affaires_brut  DECIMAL(12,2)  NOT NULL,
    total_commissions      DECIMAL(12,2)  NOT NULL,
    montant_net            DECIMAL(12,2)  NOT NULL,   -- brut − commissions = à reverser au vendeur
    PRIMARY KEY (id),
    CHECK (date_fin >= date_debut),
    FOREIGN KEY (boutique_id) REFERENCES boutique(id)
);


-- ------------------------------------------------------------------
--  Le catalogue
-- ------------------------------------------------------------------

-- Classe Categorie : un arbre de catégories.
-- « Téléphones » a pour parent « Électronique » : la table pointe vers elle-même.
CREATE TABLE categorie (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    nom              VARCHAR(100)  NOT NULL,
    description      VARCHAR(255),
    parent_id        BIGINT,                           -- NULL = catégorie de premier niveau
    taux_commission  DECIMAL(5,4),                     -- NULL = pas de taux propre
    PRIMARY KEY (id),
    FOREIGN KEY (parent_id) REFERENCES categorie(id)
);

-- Classe Produit : la fiche du produit, commune à tous les vendeurs.
-- Pas de prix ni de stock ici : ils sont dans l'offre.
CREATE TABLE produit (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    categorie_id  BIGINT        NOT NULL,
    nom           VARCHAR(200)  NOT NULL,
    description   TEXT,
    marque        VARCHAR(100),
    PRIMARY KEY (id),
    FOREIGN KEY (categorie_id) REFERENCES categorie(id),
    FULLTEXT (nom, description)                        -- recherche par mots (EF-09)
);

-- Classe AttributProduit : Couleur = Noir, Taille = M...
-- Composition : si on supprime le produit, ses attributs partent avec lui.
CREATE TABLE attribut_produit (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    produit_id  BIGINT        NOT NULL,
    nom         VARCHAR(50)   NOT NULL,
    valeur      VARCHAR(100)  NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (produit_id) REFERENCES produit(id) ON DELETE CASCADE
);

-- Classe Offre : « telle boutique vend tel produit, à tel prix ».
-- C'est la table au milieu du lien Produit * — * Boutique.
--   stock disponible = stock_physique − stock_reserve        (RG-03)
--   version sert à bloquer la double vente de la dernière unité (RG-07)
CREATE TABLE offre (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    produit_id      BIGINT         NOT NULL,
    boutique_id     BIGINT         NOT NULL,
    prix            DECIMAL(12,2)  NOT NULL,
    stock_physique  INT            NOT NULL DEFAULT 0,
    stock_reserve   INT            NOT NULL DEFAULT 0,
    seuil_alerte    INT            NOT NULL DEFAULT 5,
    etat            ENUM('NEUF','OCCASION') NOT NULL DEFAULT 'NEUF',
    actif           BOOLEAN        NOT NULL DEFAULT TRUE,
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
--  Les mouvements de stock
-- ------------------------------------------------------------------

-- Classe MouvementStock : l'historique de chaque offre (EF-13).
-- Composition : si on supprime l'offre, son historique part avec elle.
CREATE TABLE mouvement_stock (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    offre_id        BIGINT        NOT NULL,
    type            ENUM('ENTREE','SORTIE','RESERVATION','LIBERATION','AJUSTEMENT') NOT NULL,
    quantite        INT           NOT NULL,
    date_mouvement  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    motif           VARCHAR(200),
    PRIMARY KEY (id),
    FOREIGN KEY (offre_id) REFERENCES offre(id) ON DELETE CASCADE
);


-- ------------------------------------------------------------------
--  Le panier et les commandes
-- ------------------------------------------------------------------

-- Classe Panier : un seul panier par client.
CREATE TABLE panier (
    id             BIGINT    NOT NULL AUTO_INCREMENT,
    client_id      BIGINT    NOT NULL UNIQUE,
    date_creation  DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (client_id) REFERENCES utilisateur(id) ON DELETE CASCADE
);

-- Classe LignePanier : une offre mise dans le panier, avec sa quantité.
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

-- Classe Commande : l'achat du client, un seul paiement pour plusieurs vendeurs.
-- Non payée après 15 minutes, elle passe à EXPIREE (RG-06).
CREATE TABLE commande (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    numero         VARCHAR(30)    NOT NULL UNIQUE,    -- ex. CMD-2026-000001, écrit sur la facture
    client_id      BIGINT         NOT NULL,
    adresse_id     BIGINT         NOT NULL,
    statut         ENUM('EN_ATTENTE','PAYEE','EXPIREE','ANNULEE','LIVREE') NOT NULL DEFAULT 'EN_ATTENTE',
    montant_total  DECIMAL(12,2)  NOT NULL DEFAULT 0,
    date_creation  DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (client_id)  REFERENCES utilisateur(id),
    FOREIGN KEY (adresse_id) REFERENCES adresse(id)
);

-- Classe SousCommande : la part d'un vendeur dans la commande (une par vendeur).
-- Ordre des statuts : EN_ATTENTE → PAYEE → EN_PREPARATION → EXPEDIEE → LIVREE (RG-13)
CREATE TABLE sous_commande (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    commande_id    BIGINT         NOT NULL,
    boutique_id    BIGINT         NOT NULL,
    statut         ENUM('EN_ATTENTE','PAYEE','EN_PREPARATION','EXPEDIEE','LIVREE','ANNULEE')
                   NOT NULL DEFAULT 'EN_ATTENTE',
    montant_total  DECIMAL(12,2)  NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE (commande_id, boutique_id),                -- un vendeur = une seule part par commande
    FOREIGN KEY (commande_id) REFERENCES commande(id) ON DELETE CASCADE,
    FOREIGN KEY (boutique_id) REFERENCES boutique(id)
);

-- Classe LigneCommande : une offre achetée.
-- Le prix et le taux sont RECOPIÉS au moment de l'achat : si le vendeur
-- change son prix demain, la commande ne bouge pas (RG-05).
--   sous_total         = prix_unitaire × quantite
--   montant_commission = sous_total × taux_commission           (RG-09)
--   montant_net        = sous_total − montant_commission
CREATE TABLE ligne_commande (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    sous_commande_id    BIGINT         NOT NULL,
    offre_id            BIGINT         NOT NULL,
    prix_unitaire       DECIMAL(12,2)  NOT NULL,
    quantite            INT            NOT NULL,
    sous_total          DECIMAL(12,2)  NOT NULL,
    taux_commission     DECIMAL(5,4)   NOT NULL,
    montant_commission  DECIMAL(12,2)  NOT NULL,
    montant_net         DECIMAL(12,2)  NOT NULL,
    PRIMARY KEY (id),
    CHECK (quantite > 0),
    FOREIGN KEY (sous_commande_id) REFERENCES sous_commande(id) ON DELETE CASCADE,
    FOREIGN KEY (offre_id)         REFERENCES offre(id)
);


-- ------------------------------------------------------------------
--  Le paiement
-- ------------------------------------------------------------------

-- Classe Paiement : la réponse de la passerelle (ou du simulateur).
-- reference_transaction est UNIQUE : si la même confirmation arrive deux
-- fois, MySQL refuse la deuxième, donc elle ne compte qu'une fois (RG-10).
CREATE TABLE paiement (
    id                     BIGINT         NOT NULL AUTO_INCREMENT,
    commande_id            BIGINT         NOT NULL,
    montant                DECIMAL(12,2)  NOT NULL,
    statut                 ENUM('EN_ATTENTE','REUSSI','ECHOUE','REMBOURSE') NOT NULL DEFAULT 'EN_ATTENTE',
    reference_transaction  VARCHAR(100)   NOT NULL UNIQUE,
    date_paiement          DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (commande_id) REFERENCES commande(id)
);


-- ------------------------------------------------------------------
--  La livraison, le suivi et les avis
-- ------------------------------------------------------------------

-- Classe Expedition : le colis d'une sous-commande (au plus un colis par sous-commande).
CREATE TABLE expedition (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    sous_commande_id  BIGINT        NOT NULL UNIQUE,
    transporteur      VARCHAR(100)  NOT NULL,
    numero_suivi      VARCHAR(100)  NOT NULL,
    date_creation     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    FOREIGN KEY (sous_commande_id) REFERENCES sous_commande(id)
);

-- Classe EvenementSuivi : les étapes du colis, avec la date, l'heure et le lieu.
-- Composition : si on supprime l'expédition, ses événements partent avec elle.
CREATE TABLE evenement_suivi (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    expedition_id  BIGINT        NOT NULL,
    type           ENUM('PREPAREE','EXPEDIEE','EN_TRANSIT','LIVREE','ECHEC') NOT NULL,
    date           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    lieu           VARCHAR(100),
    description    VARCHAR(255),
    PRIMARY KEY (id),
    FOREIGN KEY (expedition_id) REFERENCES expedition(id) ON DELETE CASCADE
);

-- Classe Avis : la note d'un client sur un article reçu.
-- Une seule fois par ligne de commande (RG-14).
CREATE TABLE avis (
    id                 BIGINT    NOT NULL AUTO_INCREMENT,
    ligne_commande_id  BIGINT    NOT NULL UNIQUE,
    client_id          BIGINT    NOT NULL,
    note               TINYINT   NOT NULL,
    commentaire        TEXT,
    date_avis          DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CHECK (note BETWEEN 1 AND 5),
    FOREIGN KEY (ligne_commande_id) REFERENCES ligne_commande(id),
    FOREIGN KEY (client_id)         REFERENCES utilisateur(id)
);


-- ==================================================================
--  PARTIE 2 — LES DONNÉES DE TEST
-- ==================================================================
--
--  Une petite place de marché pour essayer l'application :
--    • 1 administrateur, 2 vendeurs, 1 cliente
--    • 2 boutiques validées
--    • 3 produits et 4 offres (le Tecno est vendu par les 2 boutiques)
--
--  Comptes de test (mot de passe pour tous : passer123)
--    admin@marche.sn   ADMIN
--    awa@marche.sn     VENDEUR (Boutique Awa)
--    modou@marche.sn   VENDEUR (Boutique Modou)
--    fatou@marche.sn   CLIENT
--
--  Mot de passe haché : PBKDF2WithHmacSHA256, 65 536 itérations,
--  clé de 256 bits, sel de 16 octets, sel et empreinte en Base64.
--
--  On insère toujours les parents avant les enfants.
-- ------------------------------------------------------------------

-- Le taux par défaut de la plateforme : 10 %
INSERT INTO parametre_plateforme (taux_defaut) VALUES (0.1000);

-- Les utilisateurs (ids 1 à 4)
INSERT INTO utilisateur (prenom, nom, email, telephone, mot_de_passe_hache, sel, role) VALUES
('Admin', 'Plateforme', 'admin@marche.sn', '770000000', '2pqEomd8A3csW7mJbHiMFVmCCPtcY6FjKbZ7PlsJPEk=', 'fscJJ1bIoTlAKpffDbSMQw==', 'ADMIN'),
('Awa',   'Diop',       'awa@marche.sn',   '771111111', '9T6ciwh7z/rGVuTtEYCASr39gxNvutvT6+92UKsC5Yw=', 'GnaIAlB199M6tsjJ/ZLfWw==', 'VENDEUR'),
('Modou', 'Fall',       'modou@marche.sn', '772222222', 'ZzUrf8aUV7stHr0mv7k2GwpP0iMX9qwr94wUKWgTJ6M=', 'P3jAHCdJY2w1cVwIKD0OjQ==', 'VENDEUR'),
('Fatou', 'Ndiaye',     'fatou@marche.sn', '773333333', 'm4aXiS/ruIFDsymLjVQe5P6MNiwdYoOz+b9cfuUrS5Q=', 'h1T3TgBDc3kt9UhzccfJ7w==', 'CLIENT');

-- L'adresse de livraison de Fatou (id 1)
INSERT INTO adresse (utilisateur_id, pays, ville, rue, par_defaut) VALUES
(4, 'Sénégal', 'Diamniadio', 'Cité ISEP, villa 12', TRUE);

-- Les boutiques, déjà validées par l'administrateur (ids 1 et 2)
-- Modou a un taux de commission de 8 % ; Awa suit les règles normales.
INSERT INTO boutique (vendeur_id, nom, description, type_reversement, coordonnees_reversement, statut, taux_commission) VALUES
(2, 'Boutique Awa',   'Téléphones et vêtements à petits prix', 'Wave',         '771111111', 'VALIDEE', NULL),
(3, 'Boutique Modou', 'Électronique et maroquinerie',          'Orange Money', '772222222', 'VALIDEE', 0.0800);

-- Les catégories (ids 1 à 5) : 2 catégories principales et 3 sous-catégories
-- « Téléphones » a un taux de commission de 5 %.
INSERT INTO categorie (nom, description, parent_id, taux_commission) VALUES
('Électronique', 'Appareils électroniques',  NULL, NULL),     -- id 1
('Mode',         'Vêtements et accessoires', NULL, NULL),     -- id 2
('Téléphones',   'Smartphones et mobiles',   1,    0.0500),   -- id 3
('Vêtements',    'Habits pour tous',         2,    NULL),     -- id 4
('Sacs',         'Sacs et maroquinerie',     2,    NULL);     -- id 5

-- Les produits (ids 1 à 3)
INSERT INTO produit (categorie_id, nom, description, marque) VALUES
(3, 'Tecno Spark 20',     'Smartphone 6,6 pouces, 128 Go, double SIM',     'Tecno'),
(4, 'T-shirt en coton',   'T-shirt col rond, 100 % coton',                 'Made in Sénégal'),
(5, 'Sac à main en cuir', 'Sac en cuir véritable, fabrication artisanale', 'Artisan de Thiès');

-- Les caractéristiques des produits
INSERT INTO attribut_produit (produit_id, nom, valeur) VALUES
(1, 'Couleur',  'Noir'),
(1, 'Stockage', '128 Go'),
(2, 'Couleur',  'Blanc'),
(2, 'Taille',   'M'),
(3, 'Couleur',  'Marron'),
(3, 'Matière',  'Cuir');

-- Les offres (ids 1 à 4) : le même Tecno est vendu par les deux boutiques
INSERT INTO offre (produit_id, boutique_id, prix, stock_physique, seuil_alerte, etat) VALUES
(1, 1, 85000.00, 12, 3, 'NEUF'),   -- id 1 : Tecno chez Awa
(1, 2, 82000.00,  3, 2, 'NEUF'),   -- id 2 : Tecno chez Modou
(2, 1,  5000.00, 40, 5, 'NEUF'),   -- id 3 : T-shirt chez Awa
(3, 2, 15000.00,  4, 2, 'NEUF');   -- id 4 : Sac chez Modou

-- Le stock de départ de chaque offre est une ENTREE
INSERT INTO mouvement_stock (offre_id, type, quantite, motif) VALUES
(1, 'ENTREE', 12, 'Stock initial'),
(2, 'ENTREE',  3, 'Stock initial'),
(3, 'ENTREE', 40, 'Stock initial'),
(4, 'ENTREE',  4, 'Stock initial');

-- Le panier de Fatou (vide pour l'instant)
INSERT INTO panier (client_id) VALUES (4);

-- Les commandes, paiements, expéditions et relevés seront créés
-- pendant l'utilisation de l'application.

-- Vérification : chaque ligne doit afficher un nombre
SELECT 'utilisateurs' AS table_verifiee, COUNT(*) AS nombre FROM utilisateur
UNION ALL SELECT 'boutiques', COUNT(*) FROM boutique
UNION ALL SELECT 'produits',  COUNT(*) FROM produit
UNION ALL SELECT 'offres',    COUNT(*) FROM offre;
