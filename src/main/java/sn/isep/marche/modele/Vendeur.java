package sn.isep.marche.modele;

public class Vendeur extends Utilisateur {
    public Vendeur() {}

    public Vendeur(String prenom, String nom, String email, String telephone,
                    String motDePasseHache, String sel) {
        super(prenom, nom, email, telephone, motDePasseHache, sel);                        
    }     

    @Override
    public String getRole() {
        return "VENDEUR";
    }

}