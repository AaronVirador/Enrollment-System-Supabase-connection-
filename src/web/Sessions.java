package web;

import db.Database;
import model.Role;
import model.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Logged-in users, kept in Supabase. The cookie holds a random token. The database holds only its hash,
 * and a session ends after 8 hours or when it is revoked at sign-out.
 */
public final class Sessions {

    public String create(User user) {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        try (Connection c = Database.asRole("SYSTEM", null);
             PreparedStatement ps = c.prepareStatement(
                     "insert into security.sessions (id_hash, user_id, expires_at) "
                     + "values (?, ?::uuid, now() + interval '8 hours')")) {
            ps.setString(1, hash(token));
            ps.setString(2, user.id());
            ps.executeUpdate();
            c.commit();
            return token;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not save the session", e);
        }
    }

    /** The signed-in user for this token, or null when the session is missing, expired or revoked. */
    public User get(String token) {
        if (token == null || token.isEmpty()) return null;
        try (Connection c = Database.asRole("SYSTEM", null);
             PreparedStatement ps = c.prepareStatement(
                     "select u.id::text, u.username, u.full_name, u.role "
                     + "from security.sessions s join accounts.users u on u.id = s.user_id "
                     + "where s.id_hash = ? and s.revoked_at is null and s.expires_at > now() and u.is_active")) {
            ps.setString(1, hash(token));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new User(rs.getString(1), rs.getString(2), rs.getString(3),
                        Role.valueOf(rs.getString(4)));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not check the session", e);
        }
    }

    public void remove(String token) {
        if (token == null || token.isEmpty()) return;
        try (Connection c = Database.asRole("SYSTEM", null);
             PreparedStatement ps = c.prepareStatement(
                     "update security.sessions set revoked_at = now() where id_hash = ?")) {
            ps.setString(1, hash(token));
            ps.executeUpdate();
            c.commit();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not end the session", e);
        }
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
