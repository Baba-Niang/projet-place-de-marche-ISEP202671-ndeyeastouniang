package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;

public class Panier {

    private Long id;
    private Long clientId;
    private LocalDateTime dateCreation;

    private Client client;
    private Collection<LignePanier> lignesPanier;

    public Panier() {
    }

    public Panier(Long id, Long clientId, LocalDateTime dateCreation) {
        this();
        this.id = id;
        this.clientId = clientId;
        this.dateCreation = (dateCreation != null) ? dateCreation : LocalDateTime.now();
    }

    //Méthodes métier du diagramme de classes (EF-16, RG-04)

    
    // EF-16 & RG-04 : Ajoute une offre au panier ou augmente sa quantité si elle y est déjà.
    public void ajouterOffre(Offre offre, int quantite) {
        if (offre == null) {
            throw new IllegalArgumentException("L'offre ne peut pas être nulle.");
        }
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité ajoutée doit être strictement positive.");
        }

        LignePanier ligneExistante = trouverLigneParOffre(offre);
        int quantiteTotale = quantite + (ligneExistante != null ? ligneExistante.getQuantite() : 0);

        if (quantiteTotale > offre.calculerStockDisponible()) {
            throw new IllegalStateException("La quantité demandée dépasse le stock disponible de l'offre (RG-04).");
        }

        if (ligneExistante != null) {
            ligneExistante.setQuantite(quantiteTotale);
        } else {
            LignePanier nouvelleLigne = new LignePanier();
            nouvelleLigne.setPanier(this);
            nouvelleLigne.setOffre(offre);
            nouvelleLigne.setQuantite(quantite);
            getLignesPanier().add(nouvelleLigne);
        }
    }

    // EF-16 & RG-04 : Modifie la quantité d'une offre dans le panier (la retire si <= 0).

    public void modifierOffre(Offre offre, int nouvelleQuantite) {
        if (offre == null) {
            throw new IllegalArgumentException("L'offre ne peut pas être nulle.");
        }
        if (nouvelleQuantite <= 0) {
            retirerOffre(offre);
            return;
        }
        if (nouvelleQuantite > offre.calculerStockDisponible()) {
            throw new IllegalStateException("La quantité demandée dépasse le stock disponible de l'offre (RG-04).");
        }

        LignePanier ligne = trouverLigneParOffre(offre);
        if (ligne != null) {
            ligne.setQuantite(nouvelleQuantite);
        } else {
            ajouterOffre(offre, nouvelleQuantite);
        }
    }

    // EF-16 : Retire une offre du panier.

    public void retirerOffre(Offre offre) {
        if (offre == null || lignesPanier == null) {
            return;
        }
        LignePanier ligne = trouverLigneParOffre(offre);
        if (ligne != null) {
            lignesPanier.remove(ligne);
        }
    }

    
    // Calcule le montant total estimé du panier en BigDecimal.

    public BigDecimal calculerTotal() {
        BigDecimal total = BigDecimal.ZERO;
        if (lignesPanier != null) {
            for (LignePanier ligne : lignesPanier) {
                total = total.add(ligne.calculerSousTotal());
            }
        }
        return total;
    }

    private LignePanier trouverLigneParOffre(Offre offre) {
        if (lignesPanier == null || offre == null) {
            return null;
        }
        for (LignePanier ligne : lignesPanier) {
            if (Objects.equals(ligne.getOffre(), offre)
                    || (offre.getId() != null && Objects.equals(ligne.getOffreId(), offre.getId()))) {
                return ligne;
            }
        }
        return null;
    }

    // Getters et Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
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

    public Collection<LignePanier> getLignesPanier() {
        if (lignesPanier == null) {
            lignesPanier = new HashSet<>();
        }
        return lignesPanier;
    }

    public void setLignesPanier(Collection<LignePanier> lignesPanier) {
        this.lignesPanier = (lignesPanier != null) ? lignesPanier : new HashSet<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Panier panier)) return false;
        return Objects.equals(id, panier.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Panier{id=" + id + ", clientId=" + clientId +
            ", nbArticles=" + (lignesPanier != null ? lignesPanier.size() : 0) +
            ", total=" + calculerTotal() + "}";
    }
    
}
