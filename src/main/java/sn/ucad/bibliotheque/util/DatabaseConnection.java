
package sn.ucad.bibliotheque.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:sqlite:database/bibliotheque.db";
    public static final String URL_PROPERTY = "bibliotheque.db.url";

    public static Connection getConnection() throws SQLException {

        String url = System.getProperty(URL_PROPERTY, DEFAULT_URL);
        Connection connection = DriverManager.getConnection(url);

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }

        return connection;
    }
}
