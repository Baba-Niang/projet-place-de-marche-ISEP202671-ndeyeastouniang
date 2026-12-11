package sn.isep.marche.modele;
import java.util.Objects;

public class ValeurFacette {
    private String valeur;
    private long nombre;

    private Facette facette;

    public ValeurFacette() {
        this.nombre = 0L;
    }

    public ValeurFacette(String valeur, long nombre) {
        this.valeur = valeur;
        this.nombre = Math.max(0L, nombre);
    }

    public ValeurFacette(Facette facette, String valeur, long nombre) {
        this(valeur, nombre);
        this.facette = facette;
    }

    // --- Getters et Setters ---

    public String getValeur() {
        return valeur;
    }

    public void setValeur(String valeur) {
        this.valeur = valeur;
    }

    public long getNombre() {
        return nombre;
    }

    public void setNombre(long nombre) {
        this.nombre = Math.max(0L, nombre);
    }

    public Facette getFacette() {
        return facette;
    }

    public void setFacette(Facette facette) {
        this.facette = facette;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ValeurFacette that)) return false;
        return Objects.equals(facette, that.facette)
                && Objects.equals(valeur, that.valeur);
    }

    @Override
    public int hashCode() {
        return Objects.hash(facette, valeur);
    }

    @Override
    public String toString() {
        return valeur + " (" + nombre + ")";
    }
    
}
