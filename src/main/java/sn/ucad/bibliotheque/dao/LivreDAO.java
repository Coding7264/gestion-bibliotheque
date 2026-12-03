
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
                    Livre livre = new Livre(result.getInt("id"), result.getString("titre"),
                        result.getString("auteur"), result.getInt("annee_publication"),
                        result.getString("isbn"));
                    if (result.getInt("disponible") == 0) livre.emprunter();
                    return livre;
                }
            }
        }
        return null;
    }

    /** Réserve le livre seulement s'il est encore disponible. */
    public boolean marquerIndisponible(Connection connection, int livreId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE livres SET disponible = 0 WHERE id = ? AND disponible = 1")) {
            statement.setInt(1, livreId);
            return statement.executeUpdate() == 1;
        }
    }

    /** Rend le livre disponible dans la transaction de retour. */
    public boolean marquerDisponible(Connection connection, int livreId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE livres SET disponible = 1 WHERE id = ? AND disponible = 0")) {
            statement.setInt(1, livreId);
            return statement.executeUpdate() == 1;
        }
    }

    // 1. Ajouter un livre
    public void ajouter(Livre livre) throws SQLException {

        String sql = """
            INSERT INTO livres (titre, auteur, annee_publication, isbn, disponible)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, livre.getTitre());
            statement.setString(2, livre.getAuteur());
            statement.setInt(3, livre.getAnneePublication());
            statement.setString(4, livre.getIsbn());
            statement.setInt(5, livre.estDisponible() ? 1 : 0);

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
                    Livre livre = new Livre(
                        result.getInt("id"),
                        result.getString("titre"),
                        result.getString("auteur"),
                        result.getInt("annee_publication"),
                        result.getString("isbn")
                    );

                    if (result.getInt("disponible") == 0) {
                        livre.emprunter();
                    }

                    return livre;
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

                Livre livre = new Livre(
                    result.getInt("id"),
                    result.getString("titre"),
                    result.getString("auteur"),
                    result.getInt("annee_publication"),
                    result.getString("isbn")
                );

                if (result.getInt("disponible") == 0) {
                    livre.emprunter();
                }

                livres.add(livre);
            }
        }

        return livres;
    }

    // 4. Modifier un livre
    public void modifier(Livre livre) throws SQLException {

        String sql = """
            UPDATE livres
            SET titre = ?, auteur = ?, annee_publication = ?, isbn = ?
            WHERE id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, livre.getTitre());
            statement.setString(2, livre.getAuteur());
            statement.setInt(3, livre.getAnneePublication());
            statement.setString(4, livre.getIsbn());
            statement.setInt(5, livre.getId());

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

                Livre livre = new Livre(
                    result.getInt("id"),
                    result.getString("titre"),
                    result.getString("auteur"),
                    result.getInt("annee_publication"),
                    result.getString("isbn")
                );

                if (result.getInt("disponible") == 0) {
                    livre.emprunter();
                }

                return livre;
            }
        }
    }

    return null;
}
}
