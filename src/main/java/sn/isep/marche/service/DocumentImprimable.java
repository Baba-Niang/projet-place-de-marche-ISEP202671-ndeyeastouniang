package sn.isep.marche.service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Le contenu d'un document à imprimer (EF-32, EF-33), sans aucune mise en page :
 * l'écran d'aperçu le dessine, quelle que soit sa sorte (facture, bon, étiquette, relevé).
 *
 * @param titre        « FACTURE », « BON DE PRÉPARATION »…
 * @param numero       numéro du document
 * @param date         date du document
 * @param destinataire lignes du bloc « À l'attention de » (nom, adresse…)
 * @param informations lignes du bloc d'informations (n° de commande, transporteur…)
 * @param colonnes     en-têtes du tableau
 * @param lignes       lignes du tableau (déjà formatées en texte)
 * @param totaux       paires { libellé, montant } affichées sous le tableau
 */
public record DocumentImprimable(String titre, String numero, LocalDateTime date,
                                 List<String> destinataire, List<String> informations,
                                 List<String> colonnes, List<List<String>> lignes,
                                 List<String[]> totaux) {
}
