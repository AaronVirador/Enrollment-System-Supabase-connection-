package dao;

import db.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Grade 11 results. Advisers write them only while the admin has results marking on for the school year. */
public final class ResultDao {

    /** Whether marking is on for the year, and this student's current result ("" when not marked yet). */
    public record State(boolean open, String result) {}

    public static State forStudent(String adviserId, String lrn, String schoolYear) throws SQLException {
        try (Connection c = Database.asRole("ADVISER", adviserId)) {
            boolean open = false;
            String result = "";
            try (PreparedStatement ps = c.prepareStatement(
                    "select results_open from enrollment.school_years where school_year = ?")) {
                ps.setString(1, schoolYear);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) open = rs.getBoolean(1);
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "select result from enrollment.results where lrn = ? and school_year = ?")) {
                ps.setString(1, lrn);
                ps.setString(2, schoolYear);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) result = rs.getString(1);
                }
            }
            c.commit();
            return new State(open, result);
        }
    }

    public static void set(String adviserId, String lrn, String schoolYear, String result) throws SQLException {
        try (Connection c = Database.asRole("ADVISER", adviserId);
             PreparedStatement ps = c.prepareStatement(
                     "insert into enrollment.results (lrn, school_year, result, marked_by) values (?, ?, ?, ?) "
                     + "on conflict (lrn, school_year) do update set result = excluded.result, "
                     + "marked_by = excluded.marked_by, marked_at = now()")) {
            ps.setString(1, lrn);
            ps.setString(2, schoolYear);
            ps.setString(3, result);
            ps.setString(4, adviserId);
            ps.executeUpdate();
            c.commit();
        }
    }
}
