package sn.isep.marche.modele;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
public class Produit {
    private Long id;
    private Long categorieId;
    private String nom;
    private String description;
    private String marque;

    private Categorie categorie;
    private Collection<Offre> offres;
    private Collection<AttributProduit> attributs;

    public Produit() {

    }

    public Produit(Long id, Long categorieId, String nom, String description, String marque) {
        this();
        this.id = id;
        this.categorieId = categorieId;
        this.nom = nom;
        this.description = description;
        this.marque = marque;
    }

    //Getters et Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCategorieId() {
        return categorieId;
    }

    public void setCategorieId(Long categorieId) {
        this.categorieId = categorieId;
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

    public String getMarque() {
        return marque;
    }

    public void setMarque(String marque) {
        this.marque = marque;
    }

    public Categorie getCategorie() {
        return categorie;
    }

    public void setCategorie(Categorie categorie) {
        this.categorie = categorie;
        if (categorie != null && categorie.getId() != null) {
            this.categorieId = categorie.getId();
        }
    }

    public Collection<Offre> getOffres() {
        if (offres == null) {
            offres = new HashSet<>();
        }
        return offres;
    }

    public void setOffres(Collection<Offre> offres) {
        this.offres = (offres != null) ? offres : new HashSet<>();
    }

    public void ajouterOffre(Offre offre) {
        if (offre != null && !getOffres().contains(offre)) {
            getOffres().add(offre);
            offre.setProduitId(this.id);
        }
    }

    public Collection<AttributProduit> getAttributs() {
        if (attributs == null) {
            attributs = new HashSet<>();
        }
        return attributs;
    }

    public void setAttributs(Collection<AttributProduit> attributs) {
        this.attributs = (attributs != null) ? attributs : new HashSet<>();
    }

    public void ajouterAttribut(AttributProduit attribut) {
        if (attribut != null && !getAttributs().contains(attribut)) {
            getAttributs().add(attribut);
            attribut.setProduitId(this.id);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Produit produit)) return false;
        return Objects.equals(id, produit.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Produit{id=" + id + ", categorieId=" + categorieId +
            ", nom='" + nom + "', marque='" + marque + "'}";
    }
    
}
