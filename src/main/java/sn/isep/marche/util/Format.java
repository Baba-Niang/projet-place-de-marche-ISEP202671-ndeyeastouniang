package sn.isep.marche.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Affichage commun à tous les écrans et documents : 12 500 FCFA, 14/12/2026. */
public final class Format {

    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter JOUR_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Format() {
    }

    public static String fcfa(BigDecimal montant) {
        if (montant == null) {
            return "";
        }
        DecimalFormatSymbols s = new DecimalFormatSymbols(Locale.FRANCE);
        s.setGroupingSeparator(' ');                       // espace entre les milliers
        DecimalFormat f = new DecimalFormat("#,##0", s);
        return f.format(montant.setScale(0, RoundingMode.HALF_UP)) + " FCFA";
    }

    public static String date(LocalDate d) {
        return d == null ? "" : d.format(JOUR);
    }

    public static String date(LocalDateTime d) {
        return d == null ? "" : d.format(JOUR);
    }

    public static String dateHeure(LocalDateTime d) {
        return d == null ? "" : d.format(JOUR_HEURE);
    }

    public static String pourcent(BigDecimal taux) {
        return taux == null ? "" : taux.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + " %";
    }
}
