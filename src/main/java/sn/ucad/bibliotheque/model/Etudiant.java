
package sn.ucad.bibliotheque.model;

public class Etudiant extends Personne {

    private String matricule;

    public Etudiant(int id, String nom, String prenom,
                    String email, String matricule) {

        super(id, nom, prenom, email);
        this.matricule = matricule;
    }

    public String getMatricule() {
        return matricule;
    }

    @Override
    public String getRole() {
        return "Etudiant";
    }
}
