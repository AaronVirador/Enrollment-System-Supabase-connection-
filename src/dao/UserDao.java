package dao;

import db.Database;
import model.Role;
import model.User;
import util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** Staff accounts and sign-in records in Supabase. Runs as SYSTEM, which may look up one login at a time. */
public final class UserDao {

    /** The account when the username and password match an active account, otherwise empty. */
    public Optional<User> authenticate(String username, String password) throws SQLException {
        try (Connection c = Database.asRole("SYSTEM", null)) {
            Optional<User> found = Optional.empty();
            try (PreparedStatement ps = c.prepareStatement(
                    "select id::text, username, full_name, role, password_hash "
                    + "from accounts.users where username = lower(?) and is_active")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && PasswordUtil.verify(password, rs.getString("password_hash"))) {
                        found = Optional.of(new User(rs.getString("id"), rs.getString("username"),
                                rs.getString("full_name"), Role.valueOf(rs.getString("role"))));
                    }
                }
            }
            if (found.isPresent()) {
                try (PreparedStatement ps = c.prepareStatement(
                        "update accounts.users set last_login_at = now() where id = ?::uuid")) {
                    ps.setString(1, found.get().id());
                    ps.executeUpdate();
                }
            }
            c.commit();
            return found;
        }
    }

    /** Writes one row to audit.login_events. outcome is SUCCESS, WRONG_PASSWORD, LOCKED or WRONG_ROLE. */
    public void recordLogin(String username, String outcome) throws SQLException {
        try (Connection c = Database.asRole("SYSTEM", null);
             PreparedStatement ps = c.prepareStatement(
                     "insert into audit.login_events (username, outcome) values (?, ?)")) {
            ps.setString(1, username);
            ps.setString(2, outcome);
            ps.executeUpdate();
            c.commit();
        }
    }
}
