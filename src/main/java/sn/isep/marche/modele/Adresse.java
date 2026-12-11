package sn.isep.marche.modele;

public class Adresse {
    long id;
    private long clientId;          //cle etrangere: à quel client appartient l'adresse.
    String pays;
    String ville;
    String rue;
    boolean parDefaut;

    public Adresse() {}

    public Adresse(long clientId, String pays, String ville, String rue, boolean parDefaut) {
        this.clientId = clientId;
        this.pays = pays;
        this.ville = ville;
        this.rue = rue;
        this.parDefaut = parDefaut;
    }

    public long getId() {
        return id;
    }

    public long getClientId() {
        return clientId;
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
