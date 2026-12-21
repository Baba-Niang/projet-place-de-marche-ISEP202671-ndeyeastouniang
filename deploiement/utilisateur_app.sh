#!/bin/bash
# Exécuté UNE fois par MySQL, au premier démarrage du conteneur.
# L'application ne se connecte PAS en root : elle utilise « marche_app »,
# qui peut seulement lire et modifier les données de la base marche
# (pas créer ni supprimer de table, pas toucher aux autres bases).
set -e
mysql -uroot -p"$MYSQL_ROOT_PASSWORD" <<SQL
CREATE USER IF NOT EXISTS 'marche_app'@'%' IDENTIFIED BY '${MARCHE_APP_PASSWORD}';
GRANT SELECT, INSERT, UPDATE, DELETE ON marche.* TO 'marche_app'@'%';
FLUSH PRIVILEGES;
SQL
echo "Utilisateur marche_app créé (SELECT, INSERT, UPDATE, DELETE sur marche.*)"
