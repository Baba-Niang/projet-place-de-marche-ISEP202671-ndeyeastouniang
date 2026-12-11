package sn.isep.marche.service;

import sn.isep.marche.modele.StatutPaiement;
import java.math.BigDecimal;

public interface PasserellePaiement {


    // Initie un paiement auprès de la passerelle et retourne la référence de transaction(EF-20)
    
    String initierPaiement(Long commandeId, BigDecimal montant);

    // Vérifie le résultat du paiement auprès de la passerelle( EF-21)

    StatutPaiement verifierStatut(String referenceTransaction);

    // Déclenche le remboursement d'une transaction payée(EF-24 & RG-11)
    
    boolean rembourser(String referenceTransaction, BigDecimal montant);
    
}
