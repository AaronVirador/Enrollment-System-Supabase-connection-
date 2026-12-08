package dao;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Saved enrollment forms. A form goes PENDING, then the registrar checks it: complete places the
 * student in a section with a free seat (APPROVED), or puts them on the WAITLIST when that section is
 * full. INCOMPLETE forms go back to the student with the registrar's reason.
 * shortcut: saved in memory only, so submissions are lost when the program stops;
 * move these to the enrollments table once the database owns this data.
 */
public final class EnrollmentDao {
    private EnrollmentDao() {}

    /** Placeholder list. Replace with the school's real requirement list. */
    public static final List<String> REQUIREMENTS = List.of("Form 137 (Permanent Record)", "Report card (Grade 10)",
            "PSA birth certificate", "Medical record", "Good moral certificate");

    /** One saved form. sectionId is -1 until the student has a seat. */
    public record Enrollment(String reference, String lrn, String fullName, String schoolYear,
                             String grade, String track, String electives, String status,
                             int sectionId, Map<String, String> answers) {}

    private static final Map<String, Enrollment> BY_REFERENCE = new LinkedHashMap<>();
    private static final Map<String, Enrollment> BY_LRN = new HashMap<>();
    private static final Map<String, Set<String>> RECEIVED = new HashMap<>();
    private static final Map<String, String> REASON = new HashMap<>();
    private static final Map<String, Long> WAIT_ORDER = new HashMap<>();
    private static long waitCounter = 0;
    private static int nextNumber = 101;

    public static synchronized Optional<Enrollment> findByLrn(String lrn) {
        return Optional.ofNullable(BY_LRN.get(lrn));
    }

    public static synchronized Optional<Enrollment> findByReference(String reference) {
        return Optional.ofNullable(BY_REFERENCE.get(reference));
    }

    public static synchronized List<Enrollment> all() {
        return List.copyOf(BY_REFERENCE.values());
    }

    /** The requirements the registrar has ticked for this form. */
    public static synchronized Set<String> received(String reference) {
        return Set.copyOf(RECEIVED.getOrDefault(reference, Set.of()));
    }

    /** The registrar's reason when a form was marked incomplete, or "" if none. */
    public static synchronized String reason(String reference) {
        return REASON.getOrDefault(reference, "");
    }

    /** The approved students in one section. */
    public static synchronized List<Enrollment> inSection(int sectionId) {
        return BY_REFERENCE.values().stream()
                .filter(e -> e.sectionId() == sectionId && "APPROVED".equals(e.status()))
                .toList();
    }

    /** Saves the form as PENDING. Returns empty when this LRN already has a saved form. */
    public static synchronized Optional<Enrollment> save(Map<String, String> a) {
        String lrn = a.get("lrn");
        if (BY_LRN.containsKey(lrn)) return Optional.empty();

        String reference = String.format("2026-%05d", nextNumber++);
        Enrollment e = new Enrollment(reference, lrn, fullName(a), a.get("sy"), a.get("grade"),
                a.get("track"), a.get("electives"), "PENDING", -1, new LinkedHashMap<>(a));
        BY_REFERENCE.put(reference, e);
        BY_LRN.put(lrn, e);
        return Optional.of(e);
    }

    /**
     * The registrar checks a form. "complete" needs every requirement ticked and then places the student,
     * or waitlists them when the section is full. "incomplete" needs a reason.
     * Returns null when saved, or the reason it could not be.
     */
    public static synchronized String checkRequirements(String reference, Set<String> received,
                                                        String decision, String reason) {
        Enrollment e = BY_REFERENCE.get(reference);
        if (e == null) return "That enrollment was not found.";
        if ("APPROVED".equals(e.status())) return "This student already has a seat.";
        Set<String> ticked = new HashSet<>(received);
        if ("complete".equals(decision)) {
            if (!ticked.containsAll(REQUIREMENTS)) return "Tick every requirement before marking complete.";
            RECEIVED.put(reference, ticked);
            REASON.remove(reference);
            placeOrWaitlist(e);
            return null;
        }
        if ("incomplete".equals(decision)) {
            if (reason == null || reason.isBlank()) return "Write a reason before marking incomplete.";
            RECEIVED.put(reference, ticked);
            REASON.put(reference, reason.trim());
            WAIT_ORDER.remove(reference);
            setPlacement(e, "INCOMPLETE", -1);
            return null;
        }
        return "Choose Complete or Incomplete.";
    }

    /**
     * Seats waitlisted students for one grade and electives, first come first served, after a section
     * was added. Returns how many were placed.
     */
    public static synchronized int seatWaitlisted(int grade, String electives) {
        int placed = 0;
        List<Enrollment> waiting = BY_REFERENCE.values().stream()
                .filter(e -> "WAITLISTED".equals(e.status()) && e.electives().equals(electives)
                        && gradeNumber(e.grade()) == grade)
                .sorted(Comparator.comparing(e -> WAIT_ORDER.getOrDefault(e.reference(), 0L)))
                .toList();
        for (Enrollment e : waiting) {
            int id = SectionDao.placeStudent(grade, electives);
            if (id < 0) break;
            WAIT_ORDER.remove(e.reference());
            setPlacement(e, "APPROVED", id);
            placed++;
        }
        return placed;
    }

    /** How many students are waiting for this grade and electives. */
    public static synchronized long waitlistedFor(int grade, String electives) {
        return BY_REFERENCE.values().stream()
                .filter(e -> "WAITLISTED".equals(e.status()) && e.electives().equals(electives)
                        && gradeNumber(e.grade()) == grade)
                .count();
    }

    private static void placeOrWaitlist(Enrollment e) {
        int id = SectionDao.placeStudent(gradeNumber(e.grade()), e.electives());
        if (id >= 0) {
            setPlacement(e, "APPROVED", id);
        } else {
            WAIT_ORDER.computeIfAbsent(e.reference(), k -> ++waitCounter); // keeps their place in line
            setPlacement(e, "WAITLISTED", -1);
        }
    }

    private static void setPlacement(Enrollment e, String status, int sectionId) {
        Enrollment updated = new Enrollment(e.reference(), e.lrn(), e.fullName(), e.schoolYear(),
                e.grade(), e.track(), e.electives(), status, sectionId, e.answers());
        BY_REFERENCE.put(e.reference(), updated);
        BY_LRN.put(e.lrn(), updated);
    }

    /** Row tint for a student's sex: soft blue for boys, soft rose for girls. */
    public static String sexRowClass(Enrollment e) {
        return switch (e.answers().getOrDefault("sex", "")) {
            case "MALE" -> "sex-boy";
            case "FEMALE" -> "sex-girl";
            default -> "";
        };
    }

    /** Boys first, then girls; within each, by surname and then first name (A to Z). */
    public static final Comparator<Enrollment> BY_SEX_THEN_NAME = Comparator
            .comparingInt((Enrollment e) -> switch (e.answers().getOrDefault("sex", "")) {
                case "MALE" -> 0;
                case "FEMALE" -> 1;
                default -> 2;
            })
            .thenComparing(e -> e.answers().getOrDefault("last", "").toUpperCase(java.util.Locale.ROOT))
            .thenComparing(e -> e.answers().getOrDefault("first", "").toUpperCase(java.util.Locale.ROOT));

    /** "VIRADOR, AARON JACOB, L." from the last name, first name and middle name. */
    static String fullName(Map<String, String> a) {
        String middle = a.getOrDefault("middle", "");
        String initial = middle.isEmpty() ? "" : ", " + middle.charAt(0) + ".";
        return a.getOrDefault("last", "") + ", " + a.getOrDefault("first", "") + initial;
    }

    /** "Grade 11" to 11, or -1 when the grade is not a number. */
    public static int gradeNumber(String grade) {
        try {
            return Integer.parseInt(grade.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
