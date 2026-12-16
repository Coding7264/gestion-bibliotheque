package sn.ucad.bibliotheque.service;

import sn.ucad.bibliotheque.dao.LivreDAO;
import sn.ucad.bibliotheque.model.Livre;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Operations métier disponibles pour la gestion des livres. */
public class LivreService {
    public static final List<String> CATEGORIES = List.of(
        "Informatique",
        "Mathématiques",
        "Physique",
        "Chimie",
        "Économie et gestion",
        "Droit",
        "Littérature",
        "Sciences sociales",
        "Langues",
        "Autres"
    );

    private final LivreDAO livreDAO;

    public LivreService() {
        this(new LivreDAO());
    }

    public LivreService(LivreDAO livreDAO) {
        this.livreDAO = livreDAO;
    }

    public List<Livre> listerTous() throws SQLException {
        SessionContext.requireAuthenticated();
        return livreDAO.listerTous();
    }

    public Livre rechercherParId(int id) throws SQLException {
        SessionContext.requireAuthenticated();
        return livreDAO.rechercherParId(id);
    }

    public Livre rechercherParIsbn(String isbn) throws SQLException {
        SessionContext.requireAuthenticated();
        return livreDAO.rechercherParIsbn(isbn);
    }

    public void ajouter(Livre livre) throws SQLException {
        SessionContext.requireAuthenticated();
        verifier(livre);
        verifierIsbnUnique(livre);
        livreDAO.ajouter(livre);
    }

    public void modifier(Livre livre) throws SQLException {
        SessionContext.requireAdmin();
        verifier(livre);
        verifierIsbnUnique(livre);
        int empruntsEnCours = livreDAO.compterEmpruntsEnCours(livre.getId());
        int exemplairesEmpruntes = livre.getQuantiteTotale() - livre.getQuantiteDisponible();
        if (exemplairesEmpruntes < empruntsEnCours) {
            throw new IllegalArgumentException(
                "Le stock doit tenir compte des exemplaires déjà empruntés.");
        }
        livreDAO.modifier(livre);
    }

    public void supprimer(int id) throws SQLException {
        SessionContext.requireAdmin();
        livreDAO.supprimer(id);
    }

    private void verifier(Livre livre) {
        if (livre == null || vide(livre.getTitre()) || vide(livre.getAuteur())
                || vide(livre.getIsbn()) || vide(livre.getCategorie())) {
            throw new IllegalArgumentException(
                "Le titre, l'auteur, l'ISBN et la catégorie sont obligatoires.");
        }
        if (!CATEGORIES.contains(livre.getCategorie())) {
            throw new IllegalArgumentException("Sélectionnez une catégorie valide.");
        }
        int anneeActuelle = LocalDate.now().getYear();
        if (livre.getAnneePublication() < 1 || livre.getAnneePublication() > anneeActuelle) {
            throw new IllegalArgumentException(
                "L'année doit être comprise entre 1 et " + anneeActuelle + ".");
        }
        if (livre.getQuantiteTotale() <= 0) {
            throw new IllegalArgumentException("La quantité totale doit être un entier positif.");
        }
        if (livre.getQuantiteDisponible() < 0
                || livre.getQuantiteDisponible() > livre.getQuantiteTotale()) {
            throw new IllegalArgumentException(
                "La quantité disponible doit être comprise entre 0 et la quantité totale.");
        }
    }

    private void verifierIsbnUnique(Livre livre) throws SQLException {
        Livre existant = livreDAO.rechercherParIsbn(livre.getIsbn().trim());
        if (existant != null && existant.getId() != livre.getId()) {
            throw new IllegalArgumentException("Un livre avec cet ISBN existe déjà.");
        }
    }

    private boolean vide(String valeur) {
        return valeur == null || valeur.isBlank();
    }
}
