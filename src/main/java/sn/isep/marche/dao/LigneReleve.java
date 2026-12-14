package sn.isep.marche.dao;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Une ligne du relevé vendeur (une jointure commande + ligne + produit). */
public record LigneReleve(String numeroCommande, LocalDateTime date, String produit, int quantite,
                          BigDecimal sousTotal, BigDecimal commission, BigDecimal net) {
}
