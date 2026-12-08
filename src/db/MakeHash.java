package db;

import util.PasswordUtil;

import java.util.Arrays;

/**
 * Makes the password hash for a new staff account. Run it in a terminal, type the password twice,
 * and copy the printed line into the SQL editor. The password itself is never saved.
 * java -cp "out:lib/*" db.MakeHash
 */
public final class MakeHash {
    public static void main(String[] args) {
        if (System.console() == null) {
            System.err.println("Run this in a terminal window, so the password is hidden while you type.");
            System.exit(1);
        }
        char[] first = System.console().readPassword("New password (at least 10 characters): ");
        char[] again = System.console().readPassword("Type it again: ");
        if (!Arrays.equals(first, again)) {
            System.err.println("The two passwords do not match.");
            System.exit(1);
        }
        if (first.length < 10) {
            System.err.println("Use at least 10 characters.");
            System.exit(1);
        }
        System.out.println(PasswordUtil.hash(new String(first)));
    }
}
