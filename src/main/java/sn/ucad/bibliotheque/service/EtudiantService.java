package sn.ucad.bibliotheque.service;

import sn.ucad.bibliotheque.dao.EtudiantDAO;
import sn.ucad.bibliotheque.model.Etudiant;

import java.sql.SQLException;
import java.util.List;

/** Operations métier disponibles pour la gestion des étudiants. */
public class EtudiantService {
    private final EtudiantDAO etudiantDAO;

    public EtudiantService() {
        this(new EtudiantDAO());
    }

    public EtudiantService(EtudiantDAO etudiantDAO) {
        this.etudiantDAO = etudiantDAO;
    }

    public List<Etudiant> listerTous() throws SQLException {
        SessionContext.requireAuthenticated();
        return etudiantDAO.listerTous();
    }

    public Etudiant rechercherParId(int id) throws SQLException {
        SessionContext.requireAuthenticated();
        return etudiantDAO.rechercherParId(id);
    }

    public void ajouter(Etudiant etudiant) throws SQLException {
        SessionContext.requireAuthenticated();
        verifier(etudiant);
        etudiantDAO.ajouter(etudiant);
    }

    public void modifier(Etudiant etudiant) throws SQLException {
        SessionContext.requireAdmin();
        verifier(etudiant);
        etudiantDAO.modifier(etudiant);
    }

    public void supprimer(int id) throws SQLException {
        SessionContext.requireAdmin();
        etudiantDAO.supprimer(id);
    }

    private void verifier(Etudiant etudiant) {
        if (etudiant == null || vide(etudiant.getNom()) || vide(etudiant.getPrenom())
                || vide(etudiant.getMatricule())) {
            throw new IllegalArgumentException("Nom, prénom et matricule sont obligatoires.");
        }
    }

    private boolean vide(String valeur) {
        return valeur == null || valeur.isBlank();
    }
}
