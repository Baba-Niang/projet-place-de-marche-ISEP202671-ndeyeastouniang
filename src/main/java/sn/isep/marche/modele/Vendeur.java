package sn.isep.marche.modele;

public class Vendeur extends Utilisateur {
    public Vendeur() {}

    public Vendeur(String id, String prenom, String nom, String email, String telephone,
                    String motDePasseHache, String Sel) {
        super(prenom, nom, email, telephone, motDePasseHache, Sel);                        
    }     

    @Override
    public String getRole() {
        return "VENDEUR";
    }

}