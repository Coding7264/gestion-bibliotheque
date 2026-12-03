package sn.ucad.bibliotheque.model;

public class Livre extends Document implements Empruntable {

    private String isbn;
    private boolean disponible;

    public Livre(int id, String titre, String auteur,
                 int anneePublication, String isbn) {

        super(id, titre, auteur, anneePublication);

        this.isbn = isbn;
        this.disponible = true;
    }

    public String getIsbn() {
        return isbn;
    }

    @Override
    public String getType() {
        return "Livre";
    }

    @Override
    public boolean estDisponible() {
        return disponible;
    }

    @Override
    public void emprunter() {
        if (disponible) {
            disponible = false;
        }
    }

    @Override
    public void retourner() {
        disponible = true;
    }
}
