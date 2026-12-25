-- Produits supplémentaires pour la démonstration.
-- À exécuter une seule fois, après base_marche.sql.
USE marche;

-- Une troisième boutique (même mot de passe de test que les autres comptes)
INSERT INTO utilisateur (prenom, nom, email, telephone, mot_de_passe_hache, sel, role)
SELECT 'Khady', 'Sarr', 'khady@marche.sn', '774444444', mot_de_passe_hache, sel, 'VENDEUR'
FROM (SELECT * FROM utilisateur WHERE email = 'awa@marche.sn') AS modele;
INSERT INTO boutique (vendeur_id, nom, description, type_reversement, coordonnees_reversement, statut)
SELECT id, 'Boutique Khady', 'Accessoires, chaussures et maison', 'Wave', '774444444', 'VALIDEE'
FROM utilisateur WHERE email = 'khady@marche.sn';

INSERT INTO categorie (id, nom, description, parent_id) VALUES
(6, 'Chaussures',  'Chaussures pour tous',      2),
(7, 'Accessoires', 'Montres, lunettes, casquettes', 2),
(8, 'Maison',      'Pour la maison',            NULL);

INSERT INTO produit (id, categorie_id, nom, description, marque) VALUES
(4,  6, 'Mocassins en daim',   'Mocassins souples à pompons, semelle confortable', 'Artisan de Thiès'),
(5,  7, 'Montre dorée',        'Montre à bracelet doré, cadran rond',              'Sans marque'),
(6,  7, 'Lunettes de soleil',  'Verres teintés, monture fine en métal',            'Sans marque'),
(7,  8, 'Sèche-cheveux',       'Sèche-cheveux noir, deux vitesses',                'Sans marque'),
(8,  8, 'Tasse à café',        'Grande tasse noire, intérieur jaune',              'Sans marque'),
(9,  4, 'Robe brodée',         'Robe verte en coton, broderie faite main',         'Made in Sénégal'),
(10, 4, 'Chemise à fleurs',    'Chemise légère à manches courtes',                 'Made in Sénégal'),
(11, 5, 'Sac à dos bleu',      'Sac à dos avec grande poche et sangles réglables', 'Sans marque'),
(12, 5, 'Sac de voyage',       'Grand sac de voyage avec bandoulière',             'Sans marque'),
(13, 7, 'Casquette en cuir',   'Casquette noire réglable',                         'Artisan de Thiès');

INSERT INTO attribut_produit (produit_id, nom, valeur) VALUES
(4, 'Couleur', 'Beige'), (5, 'Couleur', 'Doré'), (6, 'Couleur', 'Noir'), (9, 'Couleur', 'Vert'),
(9, 'Taille', 'M'), (10, 'Taille', 'L'), (11, 'Couleur', 'Bleu'), (12, 'Couleur', 'Bleu'), (13, 'Couleur', 'Noir');

INSERT INTO offre (produit_id, boutique_id, prix, stock_physique, seuil_alerte, etat) VALUES
(8,  3,  3500.00, 25, 5, 'NEUF'), (7,  3, 14000.00,  6, 2, 'NEUF'),
(12, 2, 18500.00,  7, 2, 'NEUF'), (13, 3,  7000.00, 12, 3, 'NEUF'),
(10, 1,  9000.00, 15, 4, 'NEUF'), (6,  3,  6000.00, 20, 5, 'NEUF'),
(11, 2, 16500.00,  2, 2, 'NEUF'), (4,  3, 22000.00,  8, 2, 'NEUF'),
(11, 3, 15500.00,  9, 2, 'NEUF'), (5,  3, 12500.00, 10, 3, 'NEUF'),
(9,  1, 17500.00,  5, 2, 'NEUF');
