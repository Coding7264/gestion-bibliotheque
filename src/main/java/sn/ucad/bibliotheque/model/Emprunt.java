
package sn.ucad.bibliotheque.model;

import java.time.LocalDate;

public class Emprunt {

    private int id;
    private Etudiant etudiant;
    private Livre livre;
    private LocalDate dateEmprunt;
    private LocalDate dateRetourPrevue;
    private LocalDate dateRetourEffective;

    public Emprunt(int id, Etudiant etudiant, Livre livre,
                   LocalDate dateEmprunt, LocalDate dateRetourPrevue) {

        this.id = id;
        this.etudiant = etudiant;
        this.livre = livre;
        this.dateEmprunt = dateEmprunt;
        this.dateRetourPrevue = dateRetourPrevue;
        this.dateRetourEffective = null;
    }

    public int getId() {
        return id;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public Livre getLivre() {
        return livre;
    }

    public LocalDate getDateEmprunt() {
        return dateEmprunt;
    }

    public LocalDate getDateRetourPrevue() {
        return dateRetourPrevue;
    }

    public LocalDate getDateRetourEffective() {
        return dateRetourEffective;
    }

    public void enregistrerRetour(LocalDate dateRetour) {
        this.dateRetourEffective = dateRetour;
    }
}
