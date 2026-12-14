package sn.isep.marche.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** RG-15 : mots de passe hachés avec sel. */
class MotDePasseUtilTest {

    @Test
    void leBonMotDePasseEstAccepteEtLeMauvaisRefuse() {
        String sel = MotDePasseUtil.genererSel();
        String hache = MotDePasseUtil.hacher("passer123", sel);
        assertTrue(MotDePasseUtil.verifier("passer123", sel, hache));
        assertFalse(MotDePasseUtil.verifier("Passer123", sel, hache));
    }

    @Test
    void deuxSelsDifferentsDonnentDeuxHachesDifferents() {
        String h1 = MotDePasseUtil.hacher("passer123", MotDePasseUtil.genererSel());
        String h2 = MotDePasseUtil.hacher("passer123", MotDePasseUtil.genererSel());
        assertNotEquals(h1, h2);
    }

    @Test
    void retrouveLeHacheDesDonneesDeTest() {
        // compte fatou@marche.sn de base_marche.sql
        assertEquals("m4aXiS/ruIFDsymLjVQe5P6MNiwdYoOz+b9cfuUrS5Q=",
                MotDePasseUtil.hacher("passer123", "h1T3TgBDc3kt9UhzccfJ7w=="));
    }
}
