
package sn.ucad.bibliotheque.model;

public abstract class Personne {

    protected int id;
    protected String nom;
    protected String prenom;
    protected String email;

    public Personne(int id, String nom, String prenom, String email) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
    }

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getEmail() {
        return email;
    }

    public abstract String getRole();
}
