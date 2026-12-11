package sn.isep.marche.modele;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
public class Commande {
    private Long id;
    private String numero;
    private Long clientId;
    private Long adresseId;
    private StatutCommande statut;
    private BigDecimal montantTotal;
    private LocalDateTime dateCreation;

    private Client client;
    private Adresse adresse;
    private Paiement paiement;
    private Collection<SousCommande> sousCommandes;

    public Commande() {
    }

    public Commande(Long id, String numero, Long clientId, Long adresseId,
                    StatutCommande statut, BigDecimal montantTotal, LocalDateTime dateCreation) {
        this();
        this.id = id;
        this.numero = numero;
        this.clientId = clientId;
        this.adresseId = adresseId;
        this.statut = (statut != null) ? statut : StatutCommande.EN_ATTENTE;
        this.montantTotal = (montantTotal != null) ? montantTotal : BigDecimal.ZERO;
        this.dateCreation = (dateCreation != null) ? dateCreation : LocalDateTime.now();
    }

    // Méthodes métier du diagramme de classes

    // Calcule la somme des montants de toutes les sous-commandes(EF-17)
    public BigDecimal calculerMontant() {
        BigDecimal total = BigDecimal.ZERO;
        if (sousCommandes != null) {
            for (SousCommande sc : sousCommandes) {
                if (sc.getMontantTotal() != null) {
                    total = total.add(sc.getMontantTotal());
                }
            }
        }
        return total;
    }

    
    // Recalcule et met à jour l'attribut montantTotal de la commande.
    
    public void mettreAJourMontant() {
        this.montantTotal = calculerMontant();
    }

    /**
     * RG-11 & EF-19 : Une commande ne peut être annulée que si elle n'est pas déjà
     * annulée/expirée/livrée et qu'aucune sous-commande n'est EXPEDIEE ou LIVREE.
     */
    public boolean peutEtreAnnulee() {
        if (this.statut == StatutCommande.ANNULEE
                || this.statut == StatutCommande.EXPIREE
                || this.statut == StatutCommande.LIVREE) {
            return false;
        }
        if (sousCommandes != null) {
            for (SousCommande sc : sousCommandes) {
                if (!sc.peutEtreAnnulee()) {
                    return false;
                }
            }
        }
        return true;
    }

    // Annule la commande et toutes ses sous-commandes( RG-11)
    public void annuler() {
        if (!peutEtreAnnulee()) {
            throw new IllegalStateException("Cette commande ne peut plus être annulée (RG-11).");
        }
        this.statut = StatutCommande.ANNULEE;
        if (sousCommandes != null) {
            for (SousCommande sc : sousCommandes) {
                sc.changerStatut(StatutSousCommande.ANNULEE);
            }
        }
    }

    // Vérifie si la commande est restée EN_ATTENTE plus de 15 minutes après sa création(RG-06)
    public boolean estExpiree() {
        if (this.statut == StatutCommande.EXPIREE) {
            return true;
        }
        if (this.statut != StatutCommande.EN_ATTENTE || this.dateCreation == null) {
            return false;
        }
        return LocalDateTime.now().isAfter(this.dateCreation.plusMinutes(15));
    }

    // Le statut d'une commande devient LIVREE lorsque toutes ses sous-commandes le sont( RG-12)

    public void mettreAJourStatut() {
        if (sousCommandes == null || sousCommandes.isEmpty()) {
            return;
        }
        boolean toutesLivrees = true;
        for (SousCommande sc : sousCommandes) {
            if (sc.getStatut() != StatutSousCommande.LIVREE) {
                toutesLivrees = false;
                break;
            }
        }
        if (toutesLivrees) {
            this.statut = StatutCommande.LIVREE;
        }
    }

    // Getters et Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public Long getAdresseId() {
        return adresseId;
    }

    public void setAdresseId(Long adresseId) {
        this.adresseId = adresseId;
    }

    public StatutCommande getStatut() {
        return statut;
    }

    public void setStatut(StatutCommande statut) {
        this.statut = statut;
    }

    public BigDecimal getMontantTotal() {
        return montantTotal;
    }

    public void setMontantTotal(BigDecimal montantTotal) {
        this.montantTotal = montantTotal;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public Client getClient() {
        return client;
    }

    public void setClient(Client client) {
        this.client = client;
        if (client != null && client.getId() != null) {
            this.clientId = client.getId();
        }
    }

    public Adresse getAdresse() {
        return adresse;
    }

    public void setAdresse(Adresse adresse) {
        this.adresse = adresse;
        if (adresse != null && adresse.getId() != null) {
            this.adresseId = adresse.getId();
        }
    }

    public Paiement getPaiement() {
        return paiement;
    }

    public void setPaiement(Paiement paiement) {
        this.paiement = paiement;
    }

    public Collection<SousCommande> getSousCommandes() {
        if (sousCommandes == null) {
            sousCommandes = new HashSet<>();
        }
        return sousCommandes;
    }

    public void setSousCommandes(Collection<SousCommande> sousCommandes) {
        this.sousCommandes = (sousCommandes != null) ? sousCommandes : new HashSet<>();
    }

    public void ajouterSousCommande(SousCommande sc) {
        if (sc != null && !getSousCommandes().contains(sc)) {
            getSousCommandes().add(sc);
            sc.setCommandeId(this.id);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Commande commande)) return false;
        return Objects.equals(id, commande.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Commande{id=" + id + ", numero='" + numero + "', clientId=" + clientId +
            ", statut=" + statut + ", montantTotal=" + montantTotal + "}";
    }
    
}
