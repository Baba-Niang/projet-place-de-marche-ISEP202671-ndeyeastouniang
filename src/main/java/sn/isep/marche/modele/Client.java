package sn.isep.marche.modele;

public class Client extends Utilisateur {

    public Client() {}

    public Client(String prenom, String nom, String email, String telephone,
                  String motDePasseHache, String sel) {
        super(prenom, nom, email, telephone, motDePasseHache, sel);
    }

    @Override
    public String getRole() {
        return "CLIENT";
    }
}