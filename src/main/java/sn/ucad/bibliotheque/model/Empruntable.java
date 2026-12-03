
package sn.ucad.bibliotheque.model;

public interface Empruntable {

    boolean estDisponible();

    void emprunter();

    void retourner();
}
