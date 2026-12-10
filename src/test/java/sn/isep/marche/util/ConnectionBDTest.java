package sn.isep.marche.util;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import org.junit.jupiter.api.Test;

public class ConnectionBDTest {
        @Test
        void laConnexionAMySqlFonctionne() throws Exception {
            try (Connection connexion = ConnexionBD.getConnection()) {
                assertTrue(connexion.isValid(2));
            }
        }
}
