package sn.isep.marche.modele;
import java.util.Objects;
public class AttributProduit {
    private Long id;
    private Long produitId;
    private String nom;
    private String valeur;

    private Produit produit;

    public AttributProduit() {
    }

    // constructeur avec id quand on connais toutes les informations
    public AttributProduit(Long id, Long produitId, String nom, String valeur) {
        this.id = id;
        this.produitId = produitId;
        this.nom = nom;
        this.valeur = valeur;
    }

    // constructeur sans id quand un vendeur crée un nouvel attribut sans id dans l'application,
    public AttributProduit(Produit produit, String nom, String valeur) {
        this.nom = nom;
        this.valeur = valeur;
        setProduit(produit);
    }

    //Getters et Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProduitId() {
        return produitId;
    }

    public void setProduitId(Long produitId) {
        this.produitId = produitId;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getValeur() {
        return valeur;
    }

    public void setValeur(String valeur) {
        this.valeur = valeur;
    }

    public Produit getProduit() {
        return produit;
    }

    public void setProduit(Produit produit) {
        this.produit = produit;
        if (produit != null && produit.getId() != null) {
            this.produitId = produit.getId();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AttributProduit that)) return false;
        if (id != null && that.id != null) {
            return Objects.equals(id, that.id);
        }
        return Objects.equals(produitId, that.produitId)
                && Objects.equals(nom, that.nom)
                && Objects.equals(valeur, that.valeur);
    }

    @Override
    public int hashCode() {
        return (id != null) ? Objects.hash(id) : Objects.hash(produitId, nom, valeur);
    }

    @Override
    public String toString() {
        return "AttributProduit{id=" + id + ", produitId=" + produitId +
            ", nom='" + nom + "', valeur='" + valeur + "'}";
    }
    
}
