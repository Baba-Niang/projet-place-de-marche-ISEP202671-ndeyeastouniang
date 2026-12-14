package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.modele.Facette;

/** Recherche à facettes dans le catalogue (EF-09 à EF-12). */
public interface RechercheDao {

    /**
     * Une page de résultats.
     * categories = la catégorie choisie ET ses sous-catégories (vide = toutes).
     */
    List<OffreVue> chercher(Connection cnx, CritereRecherche c, List<Long> categories) throws SQLException;

    /** Nombre total de résultats (pour « page 2 / 15 »). */
    long compter(Connection cnx, CritereRecherche c, List<Long> categories) throws SQLException;

    /** Pour chaque facette : les valeurs possibles et leur nombre de résultats (EF-11). */
    List<Facette> facettes(Connection cnx, CritereRecherche c, List<Long> categories) throws SQLException;
}
