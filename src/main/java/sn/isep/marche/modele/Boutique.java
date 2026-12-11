package sn.isep.marche.modele;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
public class Boutique {
    // Attribut private
    private Long id;
    private Long vendeurId;
    private String nom;
    private String description;
    private String typeReversement;
    private String coordonneesReversement;
    private StatutBoutique statut;
    private BigDecimal tauxCommission;

    // Relations avec Offre et sous commande
    private Collection<Offre> offres;
    private Collection<SousCommande> sousCommandes;

    // Constructeur vide
    public Boutique() {
    }

    // Constructeur avec parametre
    public Boutique(Long id, Long vendeurId, String nom, String description,
                    String typeReversement, String coordonneesReversement,
                    StatutBoutique statut, BigDecimal tauxCommission) {
        this();
        this.id = id;
        this.vendeurId = vendeurId;
        this.nom = nom;
        this.description = description;
        this.typeReversement = typeReversement;
        this.coordonneesReversement = coordonneesReversement;
        this.statut = (statut != null) ? statut : StatutBoutique.EN_ATTENTE;
        this.tauxCommission = tauxCommission;
    }

    // une boutique non validee ne peut pas plublier d'offre(RG1)
    public boolean peutPublierOffres() {
        return this.statut == StatutBoutique.VALIDEE;
    }   

    // getters et setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getVendeurId() {
        return vendeurId;
    }

    public void setVendeurId(Long vendeurId) {
        this.vendeurId = vendeurId;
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

    public String getTypeReversement() {
        return typeReversement;
    }

    public void setTypeReversement(String typeReversement) {
        this.typeReversement = typeReversement;
    }

    public String getCoordonneesReversement() {
        return coordonneesReversement;
    }

    public void setCoordonneesReversement(String coordonneesReversement) {
        this.coordonneesReversement = coordonneesReversement;
    }

    public StatutBoutique getStatut() {
        return statut;
    }

    public void setStatut(StatutBoutique statut) {
        this.statut = statut;
    }

    public BigDecimal getTauxCommission() {
        return tauxCommission;
    }

    public void setTauxCommission(BigDecimal tauxCommission) {
        this.tauxCommission = tauxCommission;
    }
    // méthodes techniques  pour éviter les plantages à l'exécution
    public Collection<Offre> getOffres() {
        if (offres == null) {
            offres = new HashSet<>();
        }
        return offres;
    }

    public void setOffres(Collection<Offre> offres) {
        this.offres = (offres != null) ? offres : new HashSet<>();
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
    // comparer deux objets Boutique uniquement sur la base de leur identifiant (id)

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Boutique boutique)) return false;
        return Objects.equals(id, boutique.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Boutique{id=" + id + ", nom='" + nom + "', statut=" + statut + "}";
    }

}
