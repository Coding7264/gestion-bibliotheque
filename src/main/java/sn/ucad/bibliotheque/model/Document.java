package sn.ucad.bibliotheque.model;

public abstract class Document {

    protected int id;
    protected String titre;
    protected String auteur;
    protected int anneePublication;

    public Document(int id, String titre, String auteur,
                    int anneePublication) {
        this.id = id;
        this.titre = titre;
        this.auteur = auteur;
        this.anneePublication = anneePublication;
    }

    public int getId() {
        return id;
    }

    public String getTitre() {
        return titre;
    }

    public String getAuteur() {
        return auteur;
    }

    public int getAnneePublication() {
        return anneePublication;
    }

    public abstract String getType();
}
