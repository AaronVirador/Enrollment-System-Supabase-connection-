package dao;

import db.Database;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The roster of expected students in Supabase. The enrollee form uses it to fill in an LRN. */
public final class UpcomingStudentDao {

    /**
     * The LRN of the one student whose last name, first name and birthdate match, or empty when there is no
     * match or more than one. Names ignore capital letters and extra spaces.
     */
    public static Optional<String> findLrn(String last, String first, String bday) {
        if (last.isBlank() || first.isBlank()) return Optional.empty();
        LocalDate birthdate;
        try {
            birthdate = LocalDate.parse(bday);
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
        try (Connection c = Database.asRole("ENROLLEE", null);
             PreparedStatement ps = c.prepareStatement(
                     "select lrn from enrollment.upcoming_students "
                     + "where upper(trim(last_name)) = upper(trim(?)) "
                     + "and upper(trim(first_name)) = upper(trim(?)) and birthdate = ? limit 2")) {
            ps.setString(1, last);
            ps.setString(2, first);
            ps.setDate(3, Date.valueOf(birthdate));
            List<String> lrns = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lrns.add(rs.getString(1));
            }
            c.commit();
            return lrns.size() == 1 ? Optional.of(lrns.get(0)) : Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not search the roster", e);
        }
    }
}
