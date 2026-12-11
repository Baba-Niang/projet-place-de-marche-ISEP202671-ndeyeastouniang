package sn.isep.marche.modele;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
public class Categorie {
    private Long id;
    private String nom;
    private String description;
    private Long parentId;              // NULL = catégorie de premier niveau (racine)
    private BigDecimal tauxCommission;  // Nullable : NULL = pas de taux propre (RG-08)

    private Categorie parent;
    private List<Categorie> sousCategories;
    private Collection<Produit> produits;

    public Categorie() {
    }

    public Categorie(Long id, String nom, String description, Long parentId, BigDecimal tauxCommission) {
        this();
        this.id = id;
        this.nom = nom;
        this.description = description;
        this.parentId = parentId;
        this.tauxCommission = tauxCommission;
    }

    // Méthodes métier de gestion de l'arbre (EF-05)

    
    // Indique si la catégorie est au premier niveau de l'arborescence (parent_id IS NULL).
    public boolean estRacine() {
        return this.parentId == null && this.parent == null;
    }

    // Ajoute une sous-catégorie à cette catégorie et maintient le lien parent-enfant.
    
    public void ajouterSousCategorie(Categorie sousCategorie) {
        if (sousCategorie == null) {
            return;
        }
        if (Objects.equals(this.id, sousCategorie.getId()) && this.id != null) {
            throw new IllegalArgumentException("Une catégorie ne peut pas être sa propre sous-catégorie.");
        }
        if (!getSousCategories().contains(sousCategorie)) {
            getSousCategories().add(sousCategorie);
        }
        sousCategorie.setParent(this);
    }

    // Déplace la catégorie vers un nouveau parent dans l'arbre (EF-05).
    
    public void deplacerVers(Categorie nouveauParent) {
        if (nouveauParent != null && Objects.equals(this.id, nouveauParent.getId()) && this.id != null) {
            throw new IllegalArgumentException("Une catégorie ne peut pas être déplacée sous elle-même.");
        }
        if (this.parent != null) {
            this.parent.getSousCategories().remove(this);
        }
        setParent(nouveauParent);
        if (nouveauParent != null && !nouveauParent.getSousCategories().contains(this)) {
            nouveauParent.getSousCategories().add(this);
        }
    }

    // Getters et Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public BigDecimal getTauxCommission() {
        return tauxCommission;
    }

    public void setTauxCommission(BigDecimal tauxCommission) {
        this.tauxCommission = tauxCommission;
    }

    public Categorie getParent() {
        return parent;
    }

    public void setParent(Categorie parent) {
        this.parent = parent;
        this.parentId = (parent != null) ? parent.getId() : null;
    }

    public List<Categorie> getSousCategories() {
        if (sousCategories == null) {
            sousCategories = new ArrayList<>();
        }
        return sousCategories;
    }

    public void setSousCategories(List<Categorie> sousCategories) {
        this.sousCategories = (sousCategories != null) ? sousCategories : new ArrayList<>();
    }

    public Collection<Produit> getProduits() {
        if (produits == null) {
            produits = new HashSet<>();
        }
        return produits;
    }

    public void setProduits(Collection<Produit> produits) {
        this.produits = (produits != null) ? produits : new HashSet<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Categorie categorie)) return false;
        return Objects.equals(id, categorie.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Categorie{id=" + id + ", nom='" + nom + "', parentId=" + parentId +
            ", tauxCommission=" + tauxCommission + "}";
    }
    
}
