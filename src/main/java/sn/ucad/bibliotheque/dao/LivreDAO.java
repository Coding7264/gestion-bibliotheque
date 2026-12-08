
package sn.ucad.bibliotheque.dao;

import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class LivreDAO {

    /** Recherche un livre avec une connexion appartenant à une transaction appelante. */
    public Livre rechercherParId(Connection connection, int id) throws SQLException {
        String sql = "SELECT * FROM livres WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return mapper(result);
                }
            }
        }
        return null;
    }

    /** Décrémente le stock disponible sans permettre de quantité négative. */
    public boolean decrementerStock(Connection connection, int livreId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                """
                UPDATE livres
                SET quantite_disponible = quantite_disponible - 1,
                    disponible = CASE WHEN quantite_disponible - 1 > 0 THEN 1 ELSE 0 END
                WHERE id = ? AND quantite_disponible > 0
                    AND quantite_disponible <= quantite_totale
                """)) {
            statement.setInt(1, livreId);
            return statement.executeUpdate() == 1;
        }
    }

    /** Incrémente le stock disponible sans dépasser le stock total. */
    public boolean incrementerStock(Connection connection, int livreId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                """
                UPDATE livres
                SET quantite_disponible = quantite_disponible + 1, disponible = 1
                WHERE id = ? AND quantite_disponible < quantite_totale
                """)) {
            statement.setInt(1, livreId);
            return statement.executeUpdate() == 1;
        }
    }

    // 1. Ajouter un livre
    public void ajouter(Livre livre) throws SQLException {

        String sql = """
            INSERT INTO livres (
                titre, auteur, annee_publication, isbn, disponible, categorie,
                maison_edition, quantite_totale, quantite_disponible
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, livre.getTitre());
            statement.setString(2, livre.getAuteur());
            statement.setInt(3, livre.getAnneePublication());
            statement.setString(4, livre.getIsbn());
            statement.setInt(5, livre.estDisponible() ? 1 : 0);
            remplirNouvellesDonnees(statement, livre, 6);

            statement.executeUpdate();
        }
    }

    // 2. Rechercher un livre par ISBN
    public Livre rechercherParIsbn(String isbn) throws SQLException {

        String sql = "SELECT * FROM livres WHERE isbn = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, isbn);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return mapper(result);
                }
            }
        }

        return null;
    }

    // 3. Afficher tous les livres
    public List<Livre> listerTous() throws SQLException {

        List<Livre> livres = new ArrayList<>();

        String sql = "SELECT * FROM livres";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {

                livres.add(mapper(result));
            }
        }

        return livres;
    }

    // 4. Modifier un livre
    public void modifier(Livre livre) throws SQLException {

        String sql = """
            UPDATE livres
            SET titre = ?, auteur = ?, annee_publication = ?, isbn = ?, categorie = ?,
                maison_edition = ?, quantite_totale = ?, quantite_disponible = ?, disponible = ?
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, livre.getTitre());
            statement.setString(2, livre.getAuteur());
            statement.setInt(3, livre.getAnneePublication());
            statement.setString(4, livre.getIsbn());
            remplirNouvellesDonnees(statement, livre, 5);
            statement.setInt(9, livre.estDisponible() ? 1 : 0);
            statement.setInt(10, livre.getId());

            statement.executeUpdate();
        }
    }

    // 5. Supprimer un livre
    public void supprimer(int id) throws SQLException {

        String sql = "DELETE FROM livres WHERE id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }
    public Livre rechercherParId(int id) throws SQLException {
        String sql = "SELECT * FROM livres WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return mapper(result);
                }
            }
        }
        return null;
    }

    public int compterEmpruntsEnCours(int livreId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM emprunts WHERE livre_id = ? "
            + "AND date_retour_effective IS NULL";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, livreId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt(1) : 0;
            }
        }
    }

    private void remplirNouvellesDonnees(PreparedStatement statement, Livre livre, int debut)
            throws SQLException {
        statement.setString(debut, livre.getCategorie());
        statement.setString(debut + 1, livre.getMaisonEdition());
        statement.setInt(debut + 2, livre.getQuantiteTotale());
        statement.setInt(debut + 3, livre.getQuantiteDisponible());
    }

    private Livre mapper(ResultSet result) throws SQLException {
        Livre livre = new Livre(
            result.getInt("id"),
            result.getString("titre"),
            result.getString("auteur"),
            result.getInt("annee_publication"),
            result.getString("isbn"),
            result.getString("categorie"),
            result.getString("maison_edition"),
            result.getInt("quantite_totale"),
            result.getInt("quantite_disponible")
        );
        return livre;
    }
}
