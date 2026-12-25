#!/usr/bin/env bash
# ======================================================================
#  Déploiement de la Place de marché
#
#  ./deployer.sh serveur   sur la machine qui héberge MySQL :
#                          lance MySQL dans Docker, crée la base et charge les données
#  ./deployer.sh client    sur le poste de l'utilisateur :
#                          fabrique le jar, écrit config.properties, lance l'application
#  ./deployer.sh tout      les deux à la suite (même machine)
#
#  Sous Windows : lancer depuis « Git Bash ».
# ======================================================================
set -euo pipefail

ICI="$(cd "$(dirname "$0")" && pwd)"          # le dossier deploiement/
PROJET="$(cd "$ICI/.." && pwd)"               # la racine du projet
LIVRAISON="$PROJET/livraison"                 # ce qu'on donne à l'utilisateur final

# --- les réglages (mots de passe, adresse) viennent de deploiement/reglages.conf ---
if [ ! -f "$ICI/reglages.conf" ]; then
    echo "Fichier deploiement/reglages.conf absent : copiez reglages.exemple.conf en reglages.conf et changez les mots de passe."
    exit 1
fi
set -a; source "$ICI/reglages.conf"; set +a
MYSQL_PORT="${MYSQL_PORT:-3310}"
DB_HOTE="${DB_HOTE:-localhost}"

serveur() {
    echo "1. Démarrage de MySQL dans Docker (port $MYSQL_PORT)…"
    docker compose -f "$ICI/docker-compose.yml" --env-file "$ICI/reglages.conf" up -d

    echo "2. Attente de la fin de la création de la base (premier démarrage : ~30 s)…"
    for i in $(seq 1 60); do
        if docker exec marche-mysql mysql -umarche_app -p"$MARCHE_APP_PASSWORD" -N \
               -e "SELECT COUNT(*) FROM marche.offre" >/dev/null 2>&1; then
            echo "   Base prête : $(docker exec marche-mysql mysql -umarche_app -p"$MARCHE_APP_PASSWORD" -N \
                   -e "SELECT COUNT(*) FROM marche.offre" 2>/dev/null) offres chargées."
            return 0
        fi
        sleep 2
    done
    echo "La base ne répond pas. Voir : docker logs marche-mysql"
    exit 1
}

client() {
    echo "3. Fabrication du jar exécutable (mvn package, sans les tests)…"
    (cd "$PROJET" && mvn -q -DskipTests package)

    echo "4. Préparation du dossier livraison/…"
    mkdir -p "$LIVRAISON"
    cp "$PROJET/target/place-de-marche.jar" "$LIVRAISON/"
    # config.properties EXTERNE : on peut changer de serveur sans refaire le jar
    cat > "$LIVRAISON/config.properties" <<CONFIG
db.url=jdbc:mysql://$DB_HOTE:$MYSQL_PORT/marche
db.user=marche_app
db.password=$MARCHE_APP_PASSWORD
pool.taille=10
pool.actif=true
cache.actif=true
CONFIG

    echo "5. Lancement de l'application…"
    cd "$LIVRAISON"
    java -jar place-de-marche.jar
}

case "${1:-tout}" in
    serveur) serveur ;;
    client)  client ;;
    tout)    serveur; client ;;
    *)       echo "Usage : ./deployer.sh [serveur|client|tout]"; exit 1 ;;
esac
