package sn.isep.marche.modele;

public abstract class Utilisateur {

    private Long id;
    private String prenom;
    private String nom;
    private String email;
    private String telephone;
    private String motDePasseHache;
    private String sel;                 //RG-15 pour hacher le mot de passe.

    // cette constructeur vide servira au dao d'apres mes recherche.
    public Utilisateur() {}

    public Utilisateur(String prenom, String nom, String email, String telephone,
                       String motDePasseHache, String sel) {
        // on na pas besoin de l'id dans le constructeur, car il est généré par la base de données                 
        this.prenom = prenom;
        this.nom = nom;
        this.email = email;
        this.telephone = telephone;
        this.motDePasseHache = motDePasseHache;
        this.sel = sel;
    }

    // Chaque classe fille dit quel est son rôle : c'est la valeur de la colonne « role » en base
    public abstract String getRole();

    public String getNomComplet() {
        return prenom + " " + nom;
    }

    //getters et setters de tous les attributs
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public String getMotDePasseHache() {
        return motDePasseHache;
    }

    public void setMotDePasseHache(String motDePasseHache) {
        this.motDePasseHache = motDePasseHache;
    }

    public String getSel() {
        return sel;
    }

    public void setSel(String sel) {
        this.sel = sel;
    }

}
