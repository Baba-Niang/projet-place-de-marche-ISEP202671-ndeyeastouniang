package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
public class Paiement {
    private Long id;
    private Long commandeId;
    private BigDecimal montant;
    private StatutPaiement statut;
    private String referenceTransaction;
    private LocalDateTime datePaiement;

    private Commande commande;

    public Paiement() {
    }

    public Paiement(Long id, Long commandeId, BigDecimal montant,
                    StatutPaiement statut, String referenceTransaction, LocalDateTime datePaiement) {
        this.id = id;
        this.commandeId = commandeId;
        this.montant = (montant != null) ? montant : BigDecimal.ZERO;
        this.statut = (statut != null) ? statut : StatutPaiement.EN_ATTENTE;
        this.referenceTransaction = referenceTransaction;
        this.datePaiement = (datePaiement != null) ? datePaiement : LocalDateTime.now();
    }

    // Méthodes métier du diagramme de classes


    // Indique si le paiement a été validé par la passerelle(EF-21)
    public boolean estReussi() {
        return this.statut == StatutPaiement.REUSSI;
    }

    // Marque le paiement comme REUSSI après confirmation de la passerelle(EF-21)
    
    public boolean marquerReussi() {
        if (this.statut == StatutPaiement.REMBOURSE || this.statut == StatutPaiement.REUSSI) {
            return false;
        }
        this.statut = StatutPaiement.REUSSI;
        this.datePaiement = LocalDateTime.now();
        return true;
    }

    // Marque le paiement comme ECHOUE suite au rejet de la passerelle(EF-21)
    public boolean marquerEchoue() {
        if (this.statut == StatutPaiement.REUSSI || this.statut == StatutPaiement.REMBOURSE) {
            return false;
        }
        this.statut = StatutPaiement.ECHOUE;
        this.datePaiement = LocalDateTime.now();
        return true;
    }

    // Marque le paiement comme REMBOURSE lors de l'annulation d'une commande payée( EF-24 & RG-11 )

    public boolean marquerRembourse() {
        if (this.statut != StatutPaiement.REUSSI) {
            return false;
        }
        this.statut = StatutPaiement.REMBOURSE;
        this.datePaiement = LocalDateTime.now();
        return true;
    }

    // Getters et Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCommandeId() {
        return commandeId;
    }

    public void setCommandeId(Long commandeId) {
        this.commandeId = commandeId;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public StatutPaiement getStatut() {
        return statut;
    }

    public void setStatut(StatutPaiement statut) {
        this.statut = statut;
    }

    public String getReferenceTransaction() {
        return referenceTransaction;
    }

    public void setReferenceTransaction(String referenceTransaction) {
        this.referenceTransaction = referenceTransaction;
    }

    public LocalDateTime getDatePaiement() {
        return datePaiement;
    }

    public void setDatePaiement(LocalDateTime datePaiement) {
        this.datePaiement = datePaiement;
    }

    public Commande getCommande() {
        return commande;
    }

    public void setCommande(Commande commande) {
        this.commande = commande;
        if (commande != null && commande.getId() != null) {
            this.commandeId = commande.getId();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Paiement paiement)) return false;
        return Objects.equals(id, paiement.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Paiement{id=" + id + ", commandeId=" + commandeId +
            ", montant=" + montant + ", statut=" + statut +
            ", referenceTransaction='" + referenceTransaction + "'}";
    }
    
}
