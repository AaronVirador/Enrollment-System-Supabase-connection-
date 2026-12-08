package db;

import config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Opens connections to the Supabase database. */
public final class Database {
    private Database() {}

    /** A plain connection. Use asRole(...) for anything that reads or writes app data. */
    public static Connection getConnection() throws SQLException {
        if (AppConfig.DB_URL.isEmpty() || AppConfig.DB_PASSWORD.isEmpty()) {
            throw new IllegalStateException("Set DB_URL and DB_PASSWORD environment variables first.");
        }
        return DriverManager.getConnection(AppConfig.DB_URL, AppConfig.DB_USER, AppConfig.DB_PASSWORD);
    }

    /**
     * Opens a transaction tagged with who is asking. The database's row-level rules read these
     * two values, so each person sees only what their role allows. Commit or roll back the
     * returned connection, then close it.
     *
     * @param role   ADMIN, ADVISER, REGISTRAR, ENROLLEE or SYSTEM (login work only)
     * @param userId the account id, or null when there is none (for example the public form)
     */
    public static Connection asRole(String role, String userId) throws SQLException {
        Connection c = getConnection();
        try {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(
                    "select set_config('app.role', ?, true), set_config('app.user_id', ?, true)")) {
                ps.setString(1, role);
                ps.setString(2, userId == null ? "" : userId);
                ps.execute();
            }
            return c;
        } catch (SQLException e) {
            c.close();
            throw e;
        }
    }
}
