package sn.isep.marche.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

/** Réglages de la plateforme : pour l'instant le taux de commission par défaut. */
public interface ParametreDao {

    BigDecimal tauxParDefaut(Connection cnx) throws SQLException;
}
