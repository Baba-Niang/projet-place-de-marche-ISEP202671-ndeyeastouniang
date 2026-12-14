package sn.isep.marche.modele;

public class Adresse {
    private Long id;
    private Long clientId;          //cle etrangere: à quel client appartient l'adresse.
    private String pays;
    private String ville;
    private String rue;
    private boolean parDefaut;

    public Adresse() {}

    public Adresse(Long clientId, String pays, String ville, String rue, boolean parDefaut) {
        this.clientId = clientId;
        this.pays = pays;
        this.ville = ville;
        this.rue = rue;
        this.parDefaut = parDefaut;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public String getPays() {
        return pays;
    }

    public void setPays(String pays) {
        this.pays = pays;
    }

    public String getVille() {
        return ville;
    }

    public void setVille(String ville) {
        this.ville = ville;
    }

    public String getRue() {
        return rue;
    }

    public void setRue(String rue) {
        this.rue = rue;
    }

    public boolean isParDefaut() {
        return parDefaut;
    }

    public void setParDefaut(boolean parDefaut) {
        this.parDefaut = parDefaut;
    }


    
}
