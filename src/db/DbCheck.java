package db;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Connection check. Run it once to confirm the database settings work:
 * java -cp "out:lib/*" db.DbCheck
 * It prints results only, never the password.
 */
public final class DbCheck {
    public static void main(String[] args) throws Exception {
        System.out.println("1. Connecting as role SYSTEM ...");
        try (Connection c = Database.asRole("SYSTEM", null);
             Statement st = c.createStatement()) {
            ResultSet rs = st.executeQuery("select count(*) from accounts.users");
            rs.next();
            System.out.println("   OK. Staff accounts visible to SYSTEM: " + rs.getLong(1));
            c.commit();
        }

        System.out.println("2. Checking that the public enrollee role cannot read enrollments ...");
        try (Connection c = Database.asRole("ENROLLEE", null);
             Statement st = c.createStatement()) {
            ResultSet rs = st.executeQuery("select count(*) from enrollment.enrollments");
            rs.next();
            long n = rs.getLong(1);
            System.out.println(n == 0 ? "   OK. Enrollee sees 0 rows (rules are working)."
                                      : "   PROBLEM. Enrollee can see " + n + " rows.");
            c.commit();
        }
        System.out.println("Done.");
    }
}
