package web;

import db.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Pauses sign-in after too many wrong passwords. Three wrong passwords for the same account and role
 * lock that account for 30 seconds. The count is kept in Supabase, so the lock applies on every laptop.
 */
public final class LoginLimiter {
    public static final int MAX_FAILURES = 3;
    public static final long LOCK_MILLIS = 30_000;

    /** Seconds left on the lock for this key, or 0 when sign-in may be tried. */
    public int secondsLeft(String key) {
        try (Connection c = Database.asRole("SYSTEM", null);
             PreparedStatement ps = c.prepareStatement(
                     "select ceil(extract(epoch from locked_until - now()))::int "
                     + "from security.login_throttle where throttle_key = ? and locked_until > now()")) {
            ps.setString(1, "user:" + key);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not check the sign-in pause", e);
        }
    }

    /** Counts a wrong password. Returns true when this failure starts a lock. */
    public boolean failed(String key) {
        try (Connection c = Database.asRole("SYSTEM", null);
             PreparedStatement ps = c.prepareStatement(
                     "insert into security.login_throttle (throttle_key, failures) values (?, 1) "
                     + "on conflict (throttle_key) do update set "
                     + "failures = case when login_throttle.failures + 1 >= ? then 0 else login_throttle.failures + 1 end, "
                     + "locked_until = case when login_throttle.failures + 1 >= ? "
                     + "  then now() + (? * interval '1 second') else login_throttle.locked_until end, "
                     + "updated_at = now() "
                     + "returning coalesce(locked_until > now(), false)")) {
            ps.setString(1, "user:" + key);
            ps.setInt(2, MAX_FAILURES);
            ps.setInt(3, MAX_FAILURES);
            ps.setLong(4, LOCK_MILLIS / 1000);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                boolean locked = rs.getBoolean(1);
                c.commit();
                return locked;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not record the failed sign-in", e);
        }
    }

    /** A correct sign-in clears the count and any lock. */
    public void succeeded(String key) {
        try (Connection c = Database.asRole("SYSTEM", null);
             PreparedStatement ps = c.prepareStatement(
                     "delete from security.login_throttle where throttle_key = ?")) {
            ps.setString(1, "user:" + key);
            ps.executeUpdate();
            c.commit();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not clear the sign-in count", e);
        }
    }
}
