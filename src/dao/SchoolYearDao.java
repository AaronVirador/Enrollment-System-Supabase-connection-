package dao;

import db.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** School years and the Grade 11 to Grade 12 move, run as the admin. */
public final class SchoolYearDao {

    public record SchoolYear(String year, String status) {}
    /** A roster student who is still in Grade 11 and not yet in the open school year. */
    public record Candidate(String lrn, String fullName, String fromYear) {}

    public static boolean isYear(String text) {
        return text != null && text.matches("[0-9]{4}-[0-9]{4}");
    }

    public static List<SchoolYear> all(String adminId) throws SQLException {
        try (Connection c = Database.asRole("ADMIN", adminId);
             PreparedStatement ps = c.prepareStatement(
                     "select school_year, status from enrollment.school_years order by school_year desc");
             ResultSet rs = ps.executeQuery()) {
            List<SchoolYear> years = new ArrayList<>();
            while (rs.next()) years.add(new SchoolYear(rs.getString(1), rs.getString(2)));
            c.commit();
            return years;
        }
    }

    /** The one school year open for enrollment, if any. */
    public static Optional<String> openYear(String adminId) throws SQLException {
        return all(adminId).stream().filter(y -> y.status().equals("OPEN")).map(SchoolYear::year).findFirst();
    }

    /** Opens this year for enrollment and closes whichever year was open before. */
    public static void open(String year, String adminId) throws SQLException {
        try (Connection c = Database.asRole("ADMIN", adminId)) {
            try (PreparedStatement ps = c.prepareStatement(
                    "update enrollment.school_years set status = 'CLOSED', closed_at = now() where status = 'OPEN'")) {
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "insert into enrollment.school_years (school_year, status, opened_at) values (?, 'OPEN', now()) "
                    + "on conflict (school_year) do update set status = 'OPEN', opened_at = now(), closed_at = null")) {
                ps.setString(1, year);
                ps.executeUpdate();
            }
            c.commit();
        }
    }

    /** Closes this year. Its enrollments stay as they are. */
    public static void close(String year, String adminId) throws SQLException {
        try (Connection c = Database.asRole("ADMIN", adminId);
             PreparedStatement ps = c.prepareStatement(
                     "update enrollment.school_years set status = 'CLOSED', closed_at = now() where school_year = ?")) {
            ps.setString(1, year);
            ps.executeUpdate();
            c.commit();
        }
    }

    /** Grade 11 students on the roster who are not yet in the open year. */
    public static List<Candidate> candidates(String openYear, String adminId) throws SQLException {
        try (Connection c = Database.asRole("ADMIN", adminId);
             PreparedStatement ps = c.prepareStatement(
                     "select lrn, full_name, school_year from enrollment.upcoming_students "
                     + "where grade_level = 11 and school_year <> ? order by full_name")) {
            ps.setString(1, openYear);
            List<Candidate> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(new Candidate(rs.getString(1), rs.getString(2), rs.getString(3)));
            }
            c.commit();
            return list;
        }
    }

    /** Moves every candidate to Grade 12 in the open year. Returns how many moved. */
    public static int moveToGrade12(String openYear, String adminId) throws SQLException {
        try (Connection c = Database.asRole("ADMIN", adminId);
             PreparedStatement ps = c.prepareStatement(
                     "update enrollment.upcoming_students set grade_level = 12, school_year = ? "
                     + "where grade_level = 11 and school_year <> ?")) {
            ps.setString(1, openYear);
            ps.setString(2, openYear);
            int moved = ps.executeUpdate();
            c.commit();
            return moved;
        }
    }
}
