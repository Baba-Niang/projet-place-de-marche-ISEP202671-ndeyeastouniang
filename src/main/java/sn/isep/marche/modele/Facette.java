package sn.isep.marche.modele;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
public class Facette {
    private String nom;

    private ResultatRecherche resultatRecherche;
    private List<ValeurFacette> valeurs;

    public Facette() {
    }

    public Facette(String nom) {
        this();
        this.nom = nom;
    }

    public Facette(String nom, List<ValeurFacette> valeurs) {
        this.nom = nom;
        this.valeurs = (valeurs != null) ? valeurs : new ArrayList<>();
    }

    // Méthode utilitaire

    public void ajouterValeur(ValeurFacette valeurFacette) {
        if (valeurFacette != null && !getValeurs().contains(valeurFacette)) {
            getValeurs().add(valeurFacette);
        }
    }

    //Getters et Setters

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public ResultatRecherche getResultatRecherche() {
        return resultatRecherche;
    }

    public void setResultatRecherche(ResultatRecherche resultatRecherche) {
        this.resultatRecherche = resultatRecherche;
    }

    public List<ValeurFacette> getValeurs() {
        if (valeurs == null) {
            valeurs = new ArrayList<>();
        }
        return valeurs;
    }

    public void setValeurs(List<ValeurFacette> valeurs) {
        this.valeurs = (valeurs != null) ? valeurs : new ArrayList<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Facette facette)) return false;
        return Objects.equals(nom, facette.nom);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nom);
    }

    @Override
    public String toString() {
        return "Facette{nom='" + nom + "', valeurs=" + valeurs + "}";
    }
    
}
