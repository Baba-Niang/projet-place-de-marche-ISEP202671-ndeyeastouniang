package sn.isep.marche.dao;

import sn.isep.marche.modele.Offre;

/**
 * Une offre avec les noms qu'on affiche à côté (produit, marque, boutique).
 * C'est le résultat d'UNE requête avec jointure : pas besoin d'une requête par ligne.
 */
public record OffreVue(Offre offre, String nomProduit, String marque, String nomBoutique) {
}
