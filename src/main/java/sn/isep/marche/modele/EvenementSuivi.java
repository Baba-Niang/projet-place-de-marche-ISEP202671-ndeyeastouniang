package sn.isep.marche.modele;

import java.time.LocalDateTime;
import java.util.Objects;
public class EvenementSuivi {
    private Long id;
    private Long expeditionId;
    private TypeEvenement type;
    private LocalDateTime date;
    private String lieu;
    private String description;

    private Expedition expedition;

    public EvenementSuivi() {
    }

    public EvenementSuivi(Long id, Long expeditionId, TypeEvenement type,
                        LocalDateTime date, String lieu, String description) {
        this.id = id;
        this.expeditionId = expeditionId;
        this.type = type;
        this.date = (date != null) ? date : LocalDateTime.now();
        this.lieu = lieu;
        this.description = description;
    }

    //Getters et Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getExpeditionId() {
        return expeditionId;
    }

    public void setExpeditionId(Long expeditionId) {
        this.expeditionId = expeditionId;
    }

    public TypeEvenement getType() {
        return type;
    }

    public void setType(TypeEvenement type) {
        this.type = type;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    public String getLieu() {
        return lieu;
    }

    public void setLieu(String lieu) {
        this.lieu = lieu;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Expedition getExpedition() {
        return expedition;
    }

    public void setExpedition(Expedition expedition) {
        this.expedition = expedition;
        if (expedition != null && expedition.getId() != null) {
            this.expeditionId = expedition.getId();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EvenementSuivi that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "EvenementSuivi{id=" + id + ", expeditionId=" + expeditionId +
            ", type=" + type + ", date=" + date + ", lieu='" + lieu + "'}";
    }
    
}
