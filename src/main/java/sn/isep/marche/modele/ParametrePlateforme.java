package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.util.Objects;
public class ParametrePlateforme {
    public static final BigDecimal TAUX_COMMISSION_PAR_DEFAUT = new BigDecimal("0.1000");

    private Long id;
    private BigDecimal tauxDefaut;

    public ParametrePlateforme() {
        this.tauxDefaut = TAUX_COMMISSION_PAR_DEFAUT;
    }

    public ParametrePlateforme(Long id, BigDecimal tauxDefaut) {
        this.id = id;
        setTauxDefaut(tauxDefaut);
    }

    //Getters et Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public BigDecimal getTauxDefaut() {
        return tauxDefaut;
    }

    public void setTauxDefaut(BigDecimal tauxDefaut) {
        if (tauxDefaut == null) {
            this.tauxDefaut = TAUX_COMMISSION_PAR_DEFAUT;
            return;
        }
        if (tauxDefaut.compareTo(BigDecimal.ZERO) < 0 || tauxDefaut.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("Le taux par défaut doit être compris entre 0 et 1 (ex. 0.1000 pour 10 %).");
        }
        this.tauxDefaut = tauxDefaut;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ParametrePlateforme that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "ParametrePlateforme{id=" + id + ", tauxDefaut=" + tauxDefaut + "}";
    }
    
}
