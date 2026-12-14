package sn.isep.marche.util;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hachage des mots de passe avec sel (RG-15).
 *
 * Inscription : sel = genererSel()  puis  hache = hacher(motDePasse, sel)
 *               -> on enregistre hache et sel dans la table utilisateur.
 * Connexion   : verifier(motDePasseSaisi, selEnBase, hacheEnBase)
 *               -> on refait le même calcul et on compare.
 */
public final class MotDePasseUtil {

    private static final String ALGORITHME = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 65536;   // nombre de tours : rend l'attaque lente
    private static final int TAILLE_CLE = 256;     // taille du résultat en bits
    private static final int TAILLE_SEL = 16;      // 16 octets aléatoires

    private MotDePasseUtil() {
    }

    /** Fabrique un sel aléatoire, écrit en Base64 (texte). */
    public static String genererSel() {
        byte[] sel = new byte[TAILLE_SEL];
        new SecureRandom().nextBytes(sel);
        return Base64.getEncoder().encodeToString(sel);
    }

    /** Calcule le haché du mot de passe avec ce sel, écrit en Base64. */
    public static String hacher(String motDePasse, String sel) {
        try {
            PBEKeySpec spec = new PBEKeySpec(motDePasse.toCharArray(),
                    Base64.getDecoder().decode(sel), ITERATIONS, TAILLE_CLE);
            byte[] hache = SecretKeyFactory.getInstance(ALGORITHME).generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(hache);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Hachage impossible", e);
        }
    }

    /** Vrai si le mot de passe saisi donne le même haché que celui de la base. */
    public static boolean verifier(String motDePasse, String sel, String hacheAttendu) {
        String hacheCalcule = hacher(motDePasse, sel);
        // comparaison en temps constant : ne révèle pas où les textes diffèrent
        return MessageDigest.isEqual(hacheCalcule.getBytes(), hacheAttendu.getBytes());
    }
}
