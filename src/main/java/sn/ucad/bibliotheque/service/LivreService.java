package sn.ucad.bibliotheque.service;

import sn.ucad.bibliotheque.dao.LivreDAO;
import sn.ucad.bibliotheque.model.Livre;

import java.sql.SQLException;
import java.util.List;

/** Operations métier disponibles pour la gestion des livres. */
public class LivreService {
    private final LivreDAO livreDAO;

    public LivreService() {
        this(new LivreDAO());
    }

    public LivreService(LivreDAO livreDAO) {
        this.livreDAO = livreDAO;
    }

    public List<Livre> listerTous() throws SQLException {
        return livreDAO.listerTous();
    }

    public Livre rechercherParId(int id) throws SQLException {
        return livreDAO.rechercherParId(id);
    }

    public Livre rechercherParIsbn(String isbn) throws SQLException {
        return livreDAO.rechercherParIsbn(isbn);
    }

    public void ajouter(Livre livre) throws SQLException {
        verifier(livre);
        livreDAO.ajouter(livre);
    }

    public void modifier(Livre livre) throws SQLException {
        verifier(livre);
        livreDAO.modifier(livre);
    }

    public void supprimer(int id) throws SQLException {
        livreDAO.supprimer(id);
    }

    private void verifier(Livre livre) {
        if (livre == null || vide(livre.getTitre()) || vide(livre.getAuteur())) {
            throw new IllegalArgumentException("Le titre et l'auteur sont obligatoires.");
        }
        if (livre.getAnneePublication() < 0) {
            throw new IllegalArgumentException("L'année de publication est invalide.");
        }
    }

    private boolean vide(String valeur) {
        return valeur == null || valeur.isBlank();
    }
}
