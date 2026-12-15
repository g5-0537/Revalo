package revalo;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens a connection to the local REVALO Viva database. */
public final class Database {
    private Database() { }

    public static Connection connect() throws SQLException 
    {
        String url = System.getenv().getOrDefault("REVALO_DB_URL","jdbc:mysql://localhost:3306/revalo_viva?serverTimezone=UTC");
        String user = System.getenv("REVALO_DB_USER");
        String password = System.getenv("REVALO_DB_PASSWORD");
        if (user == null || password == null) 
        {
            throw new SQLException("Set REVALO_DB_USER and REVALO_DB_PASSWORD first.");
        }
        return DriverManager.getConnection(url, user, password);
    }
}
