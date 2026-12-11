package sn.isep.marche.modele;

public class Administrateur extends Utilisateur {
    public Administrateur() {}

    public Administrateur(String prenom, String nom, String email, String telephone,
                            String motDePasseHache, String sel) {
        super (prenom, nom, email, telephone, motDePasseHache, sel);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }
    
}
