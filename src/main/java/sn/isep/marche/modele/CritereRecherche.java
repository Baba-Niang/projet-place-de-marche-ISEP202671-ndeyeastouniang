package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
public class CritereRecherche {
    public static final int TAILLE_PAGE_DEFAUT = 20;
    public static final int TAILLE_PAGE_MAX = 50; // Contrainte Section 7 : taille maximale 50

    // Recherche plein texte(EF-09)
    private String motCle;

    // Filtres combinables( EF-10)
    private Long categorieId;
    private BigDecimal prixMin;
    private BigDecimal prixMax;
    private Long boutiqueId;
    private String marque;
    private EtatOffre etat;
    private Map<String, List<String>> attributs;
    private boolean disponibleUniquement;
    private Double noteMin;

    // Tri (via l'enum externe CritereTri) et pagination(EF-12)
    private TriRecherche critereTri;
    private int page;
    private int taillePage;

    public CritereRecherche() {
        this.attributs = new HashMap<>();
        this.disponibleUniquement = false;
        this.critereTri = TriRecherche.PERTINENCE;
        this.page = 1;
        this.taillePage = TAILLE_PAGE_DEFAUT;
    }

    // Méthodes utilitaires

    public int getOffset() {
        int pageValide = Math.max(1, this.page);
        return (pageValide - 1) * getTaillePage();
    }

    public void ajouterFiltreAttribut(String nomAttribut, String valeur) {
        if (nomAttribut == null || nomAttribut.isBlank() || valeur == null || valeur.isBlank()) {
            return;
        }
        getAttributs().computeIfAbsent(nomAttribut, k -> new ArrayList<>()).add(valeur);
    }

    public boolean aMotCle() {
        return this.motCle != null && !this.motCle.trim().isEmpty();
    }

    public void reinitialiser() {
        this.motCle = null;
        this.categorieId = null;
        this.prixMin = null;
        this.prixMax = null;
        this.boutiqueId = null;
        this.marque = null;
        this.etat = null;
        this.attributs = new HashMap<>();
        this.disponibleUniquement = false;
        this.noteMin = null;
        this.critereTri = TriRecherche.PERTINENCE;
        this.page = 1;
        this.taillePage = TAILLE_PAGE_DEFAUT;
    }

    // Getters et Setters

    public String getMotCle() {
        return motCle;
    }

    public void setMotCle(String motCle) {
        this.motCle = motCle;
    }

    public Long getCategorieId() {
        return categorieId;
    }

    public void setCategorieId(Long categorieId) {
        this.categorieId = categorieId;
    }

    public BigDecimal getPrixMin() {
        return prixMin;
    }

    public void setPrixMin(BigDecimal prixMin) {
        this.prixMin = prixMin;
    }

    public BigDecimal getPrixMax() {
        return prixMax;
    }

    public void setPrixMax(BigDecimal prixMax) {
        this.prixMax = prixMax;
    }

    public Long getBoutiqueId() {
        return boutiqueId;
    }

    public void setBoutiqueId(Long boutiqueId) {
        this.boutiqueId = boutiqueId;
    }

    public String getMarque() {
        return marque;
    }

    public void setMarque(String marque) {
        this.marque = marque;
    }

    public EtatOffre getEtat() {
        return etat;
    }

    public void setEtat(EtatOffre etat) {
        this.etat = etat;
    }

    public Map<String, List<String>> getAttributs() {
        if (attributs == null) {
            attributs = new HashMap<>();
        }
        return attributs;
    }

    public void setAttributs(Map<String, List<String>> attributs) {
        this.attributs = (attributs != null) ? attributs : new HashMap<>();
    }

    public boolean isDisponibleUniquement() {
        return disponibleUniquement;
    }

    public void setDisponibleUniquement(boolean disponibleUniquement) {
        this.disponibleUniquement = disponibleUniquement;
    }

    public Double getNoteMin() {
        return noteMin;
    }

    public void setNoteMin(Double noteMin) {
        this.noteMin = noteMin;
    }

    public TriRecherche getCritereTri() {
        return (critereTri != null) ? critereTri : TriRecherche.PERTINENCE;
    }

    public void setCritereTri(TriRecherche critereTri) {
        this.critereTri = critereTri;
    }

    public int getPage() {
        return Math.max(1, page);
    }

    public void setPage(int page) {
        this.page = Math.max(1, page);
    }

    public int getTaillePage() {
        if (taillePage <= 0) {
            return TAILLE_PAGE_DEFAUT;
        }
        return Math.min(taillePage, TAILLE_PAGE_MAX);
    }

    public void setTaillePage(int taillePage) {
        if (taillePage <= 0) {
            this.taillePage = TAILLE_PAGE_DEFAUT;
        } else {
            this.taillePage = Math.min(taillePage, TAILLE_PAGE_MAX);
        }
    }

    @Override
    public String toString() {
        return "CritereRecherche{" +
                "motCle='" + motCle + '\'' +
                ", categorieId=" + categorieId +
                ", prixMin=" + prixMin +
                ", prixMax=" + prixMax +
                ", boutiqueId=" + boutiqueId +
                ", marque='" + marque + '\'' +
                ", etat=" + etat +
                ", disponibleUniquement=" + disponibleUniquement +
                ", noteMin=" + noteMin +
                ", critereTri=" + critereTri +
                ", page=" + page +
                ", taillePage=" + taillePage +
                '}';
    }
    
}
