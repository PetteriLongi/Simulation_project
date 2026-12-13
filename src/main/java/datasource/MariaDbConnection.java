package datasource;

import java.io.FileReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages a shared JDBC connection to MariaDB using settings from {@code config/db.properties}.
 */
public class MariaDbConnection {

    private static final String CONFIG_PATH = "config/db.properties";
    private static Connection conn = null;

    /**
     * Returns an open MariaDB connection, opening a new one if needed.
     *
     * @return active database connection
     * @throws SQLException if the config file cannot be read or the database connection fails
     */
    public static Connection getConnection() throws SQLException {
        if (conn == null || conn.isClosed()) {
            Properties props = new Properties();
            try (FileReader reader = new FileReader(CONFIG_PATH)) {
                props.load(reader);
            } catch (IOException e) {
                throw new SQLException("Could not read " + CONFIG_PATH + ": " + e.getMessage(), e);
            }

            String url = props.getProperty("db.url");
            String user = props.getProperty("db.user");
            String password = props.getProperty("db.password");
            conn = DriverManager.getConnection(url, user, password);
        }
        return conn;
    }

    /**
     * Closes the shared database connection if it is open.
     */
    public static void terminate() {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            conn = null;
        }
    }
}
