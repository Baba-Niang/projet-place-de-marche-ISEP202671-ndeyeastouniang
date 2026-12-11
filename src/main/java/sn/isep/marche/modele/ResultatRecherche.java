package sn.isep.marche.modele;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ResultatRecherche {
    private List<Offre> resultats;
    private long total;
    private int page;
    private int taille;

    private List<Facette> facettes;

    public ResultatRecherche() {
    }

    public ResultatRecherche(List<Offre> resultats, long total, int page, int taille) {
        this();
        this.resultats = (resultats != null) ? resultats : new ArrayList<>();
        this.total = Math.max(0L, total);
        this.page = Math.max(1, page);
        this.taille = (taille > 0) ? taille : 20;
    }

    public ResultatRecherche(List<Offre> resultats, long total, int page, int taille, List<Facette> facettes) {
        this(resultats, total, page, taille);
        this.facettes = (facettes != null) ? facettes : new ArrayList<>();
    }

    // --- Méthode métier du diagramme de classes (EF-12) ---

    /**
     * Calcule le nombre total de pages disponibles en fonction de 'total' et 'taille'.
     */
    public int nombrePages() {
        if (this.total <= 0 || this.taille <= 0) {
            return 0;
        }
        return (int) Math.ceil((double) this.total / this.taille);
    }

    // --- Méthodes utilitaires ---

    public void ajouterFacette(Facette facette) {
        if (facette != null && !getFacettes().contains(facette)) {
            getFacettes().add(facette);
            facette.setResultatRecherche(this);
        }
    }

    // --- Getters et Setters ---

    public List<Offre> getResultats() {
        if (resultats == null) {
            resultats = new ArrayList<>();
        }
        return resultats;
    }

    public void setResultats(List<Offre> resultats) {
        this.resultats = (resultats != null) ? resultats : new ArrayList<>();
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = Math.max(0L, total);
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = Math.max(1, page);
    }

    public int getTaille() {
        return taille;
    }

    public void setTaille(int taille) {
        if (taille > 0) {
            this.taille = taille;
        }
    }

    public List<Facette> getFacettes() {
        if (facettes == null) {
            facettes = new ArrayList<>();
        }
        return facettes;
    }

    public void setFacettes(List<Facette> facettes) {
        this.facettes = (facettes != null) ? facettes : new ArrayList<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ResultatRecherche that)) return false;
        return total == that.total
                && page == that.page
                && taille == that.taille
                && Objects.equals(resultats, that.resultats)
                && Objects.equals(facettes, that.facettes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(resultats, total, page, taille, facettes);
    }

    @Override
    public String toString() {
        return "ResultatRecherche{nbResultats=" + getResultats().size() +
            ", total=" + total + ", page=" + page + "/" + nombrePages() +
            ", nbFacettes=" + getFacettes().size() + "}";
    }
}
