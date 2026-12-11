package sn.isep.marche.service;
import  sn.isep.marche.modele.StatutPaiement;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
public class PasserelleModeTest implements PasserellePaiement {

    private final Map<String, StatutPaiement> transactions = new ConcurrentHashMap<>();
    private boolean simulerEchec = false;

    public PasserelleModeTest() {
    }

    public PasserelleModeTest(boolean simulerEchec) {
        this.simulerEchec = simulerEchec;
    }

    public void setSimulerEchec(boolean simulerEchec) {
        this.simulerEchec = simulerEchec;
    }

    @Override
    public String initierPaiement(Long commandeId, BigDecimal montant) {
        if (commandeId == null || montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Identifiant de commande ou montant invalide.");
        }

        String referenceTransaction = "TEST-" + UUID.randomUUID();

        if (simulerEchec) {
            transactions.put(referenceTransaction, StatutPaiement.ECHOUE);
        } else {
            transactions.put(referenceTransaction, StatutPaiement.REUSSI);
        }

        return referenceTransaction;
    }

    @Override
    public StatutPaiement verifierStatut(String referenceTransaction) {
        if (referenceTransaction == null || referenceTransaction.isBlank()) {
            return StatutPaiement.ECHOUE;
        }
        return transactions.getOrDefault(referenceTransaction, StatutPaiement.ECHOUE);
    }

    @Override
    public boolean rembourser(String referenceTransaction, BigDecimal montant) {
        if (referenceTransaction == null || montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        if (transactions.get(referenceTransaction) == StatutPaiement.REUSSI) {
            transactions.put(referenceTransaction, StatutPaiement.REMBOURSE);
            return true;
        }
        return false;
    }
    
}
