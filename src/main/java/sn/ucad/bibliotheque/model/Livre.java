package sn.ucad.bibliotheque.model;

public class Livre extends Document implements Empruntable {

    private String isbn;
    private String categorie;
    private String maisonEdition;
    private int quantiteTotale;
    private int quantiteDisponible;

    public Livre(int id, String titre, String auteur,
                 int anneePublication, String isbn) {
        this(id, titre, auteur, anneePublication, isbn, "Autres", null, 1, 1);
    }

    public Livre(int id, String titre, String auteur, int anneePublication, String isbn,
                 String categorie, String maisonEdition, int quantiteTotale, int quantiteDisponible) {

        super(id, titre, auteur, anneePublication);

        this.isbn = isbn;
        this.categorie = categorie;
        this.maisonEdition = maisonEdition;
        this.quantiteTotale = quantiteTotale;
        this.quantiteDisponible = quantiteDisponible;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getCategorie() {
        return categorie;
    }

    public String getMaisonEdition() {
        return maisonEdition;
    }

    public int getQuantiteTotale() {
        return quantiteTotale;
    }

    public int getQuantiteDisponible() {
        return quantiteDisponible;
    }

    @Override
    public String getType() {
        return "Livre";
    }

    @Override
    public boolean estDisponible() {
        return quantiteDisponible > 0;
    }

    @Override
    public void emprunter() {
        if (quantiteDisponible > 0) {
            quantiteDisponible--;
        }
    }

    @Override
    public void retourner() {
        if (quantiteDisponible < quantiteTotale) {
            quantiteDisponible++;
        }
    }
}
