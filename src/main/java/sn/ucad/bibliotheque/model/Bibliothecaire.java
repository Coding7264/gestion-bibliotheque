
package sn.ucad.bibliotheque.model;

public class Bibliothecaire extends Personne {

    private String matriculeProfessionnel;

    public Bibliothecaire(int id, String nom, String prenom,
                          String email, String matriculeProfessionnel) {

        super(id, nom, prenom, email);
        this.matriculeProfessionnel = matriculeProfessionnel;
    }

    public String getMatriculeProfessionnel() {
        return matriculeProfessionnel;
    }

    @Override
    public String getRole() {
        return "Bibliothecaire";
    }
}
