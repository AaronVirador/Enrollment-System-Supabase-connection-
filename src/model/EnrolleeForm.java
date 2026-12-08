package model;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.function.Function;

/**
 * The enrollee form: every question, what it accepts, and the checks the server runs.
 * Beginner tip: to add or change a question, edit the list in build() below.
 * Rule names: name, text, alnum, digits, sy. The same rules run in the browser (EnrolleePage).
 */
public final class EnrolleeForm {
    private EnrolleeForm() {}

    public enum Kind { TEXT, DATE, SELECT, RADIO, CHECK }

    /** One question. Use the helper methods (asRequired, full, withLength, withHint) to change it. */
    public record Field(String name, String label, Kind kind, String rule, boolean required,
                        boolean fullWidth, int length, List<String> options, String hint) {
        public Field asRequired()       { return new Field(name, label, kind, rule, true, fullWidth, length, options, hint); }
        public Field full()             { return new Field(name, label, kind, rule, required, true, length, options, hint); }
        public Field withLength(int n)  { return new Field(name, label, kind, rule, required, fullWidth, n, options, hint); }
        public Field withHint(String h) { return new Field(name, label, kind, rule, required, fullWidth, length, options, h); }
    }

    /** A group of questions shown under one heading. note is an optional paragraph. */
    public record FormSection(String title, String note, List<Field> fields) {}

    /** Checkbox wording and order follow the printed Annex 1, so the printed copy matches. */
    public static final List<String> DIAGNOSIS = List.of(
            "Attention Deficit Hyperactivity Disorder", "Autism Spectrum Disorder", "Cerebral Palsy",
            "Emotional-Behavior Disorder", "Hearing Impairment", "Intellectual Disability",
            "Learning Disability", "Multiple Disabilities", "Orthopedic/Physical Handicap",
            "Speech/Language Disorder", "Special Health Problem/Chronic Disease: Cancer",
            "Special Health Problem/Chronic Disease: Non-Cancer", "Visual Impairment: Blind",
            "Visual Impairment: Low Vision");

    public static final List<String> MANIFESTATIONS = List.of(
            "Difficulty in Applying Knowledge", "Difficulty in Communicating",
            "Difficulty in Displaying Interpersonal Behavior (Emotional and Behavioral)", "Difficulty in Hearing",
            "Difficulty in Mobility (Walking, Climbing and Grasping)", "Difficulty in Performing Adaptive Skills (Self-Care)",
            "Difficulty in Remembering, Concentrating, Paying Attention and Understanding", "Difficulty in Seeing");

    public static final List<String> MODALITIES = List.of(
            "Blended (Combination)", "Educational Television", "Homeschooling", "Modular (Digital)",
            "Modular (Print)", "Online", "Radio-Based Television");

    private static final List<String> ADDRESS_PARTS = List.of("house", "street", "brgy", "city", "province", "zip");

    /** Electives offered under each track. The form shows only the ones for the chosen track. */
    public static final Map<String, List<String>> ELECTIVES_BY_TRACK = new LinkedHashMap<>();
    static {
        ELECTIVES_BY_TRACK.put("Academic", List.of("Biology", "Chemistry", "ABM"));
        ELECTIVES_BY_TRACK.put("TechPro", List.of("Computer Programming", "Computer Systems Servicing", "Cookery", "Drafting"));
    }
    private static final List<String> ALL_ELECTIVES = ELECTIVES_BY_TRACK.values().stream().flatMap(List::stream).toList();

    public static List<String> electivesFor(String track) {
        return ELECTIVES_BY_TRACK.getOrDefault(track, List.of());
    }

    /** The track-to-electives map as JavaScript, for the browser to filter the Electives list. */
    public static String electivesJson() {
        return "{" + ELECTIVES_BY_TRACK.entrySet().stream()
                .map(e -> "\"" + e.getKey() + "\":[" + e.getValue().stream()
                        .map(v -> "\"" + v + "\"").collect(Collectors.joining(",")) + "]")
                .collect(Collectors.joining(",")) + "}";
    }

    private static final List<FormSection> SECTIONS = build();

    public static List<FormSection> sections() {
        return SECTIONS;
    }

    // ---------- the questions ----------

    private static List<FormSection> build() {
        List<FormSection> s = new ArrayList<>();

        s.add(sec("1. School Year and Grade Level", "",
                select("sy", "School Year", "2026-2027").asRequired(),
                select("grade", "Grade Level to Enroll", "Grade 11", "Grade 12").asRequired(),
                text("lrn", "Learner Reference No. (LRN)", "digits").withLength(12).asRequired()
                        .withHint("Required. Exactly 12 digits. You log in with this number.")));

        s.add(sec("3. Learner's Personal Information", "",
                text("psa", "PSA Birth Certificate No.", "alnum").full().withHint("If available"),
                text("last", "Last Name", "name").asRequired(),
                text("first", "First Name", "name").asRequired(),
                text("middle", "Middle Name", "name"),
                select("ext", "Extension Name", "NONE", "JR", "SR", "I", "II", "III", "IV", "V"),
                date("bday", "Birthdate").asRequired(),
                radio("sex", "Sex", "MALE", "FEMALE").asRequired(),
                text("pob", "Place of Birth (Municipality/City)", "text").asRequired(),
                text("religion", "Religion", "text"),
                text("tongue", "Mother Tongue", "text"),
                radio("ip", "Belongs to an Indigenous Peoples (IP) community?", "YES", "NO").full(),
                text("ip_specify", "If yes, specify", "text").full(),
                radio("fourps", "Is your family a 4Ps beneficiary?", "YES", "NO").full(),
                text("fourps_id", "4Ps Household ID (if yes)", "digits").full()));

        s.add(sec("Current Address", "",
                text("cur_house", "House No.", "alnum"),
                text("cur_street", "Sitio / Street Name", "text"),
                text("cur_brgy", "Barangay", "text").asRequired(),
                text("cur_city", "Municipality / City", "text").asRequired(),
                text("cur_province", "Province", "text").asRequired(),
                text("cur_zip", "ZIP Code", "digits").withLength(4)));

        s.add(sec("Permanent Address", "",
                check("perm_same", "SAME AS CURRENT ADDRESS").full(),
                text("perm_house", "House No.", "alnum"),
                text("perm_street", "Sitio / Street Name", "text"),
                text("perm_brgy", "Barangay", "text"),
                text("perm_city", "Municipality / City", "text"),
                text("perm_province", "Province", "text"),
                text("perm_zip", "ZIP Code", "digits").withLength(4)));

        s.add(sec("4. Parent's / Guardian's Information", "",
                text("father_last", "Father - Last Name", "name"),
                text("father_first", "Father - First Name", "name"),
                text("father_middle", "Father - Middle Name", "name"),
                text("father_phone", "Father - Phone", "digits").withLength(11).withHint("09XXXXXXXXX"),
                text("mother_last", "Mother's Maiden - Last Name", "name"),
                text("mother_first", "Mother's Maiden - First Name", "name"),
                text("mother_middle", "Mother's Maiden - Middle Name", "name"),
                text("mother_phone", "Mother - Phone", "digits").withLength(11).withHint("09XXXXXXXXX"),
                text("guardian_last", "Legal Guardian (if not parent) - Last Name", "name"),
                text("guardian_first", "Legal Guardian - First Name", "name"),
                text("guardian_middle", "Legal Guardian - Middle Name", "name"),
                text("guardian_phone", "Legal Guardian - Phone", "digits").withLength(11).withHint("09XXXXXXXXX")));

        s.add(sec("5. Special Needs Education (SNED)", "",
                radio("sned", "Under the SNED program?", "YES", "NO").full(),
                radio("pwd", "Has a PWD ID?", "YES", "NO").full()));

        s.add(sec("5a. SNED diagnosis from a licensed medical specialist",
                "If yes, choose from the diagnosis list OR the manifestations list, not both.",
                checks("dx", DIAGNOSIS)));

        s.add(sec("5b. SNED manifestations", "", checks("mf", MANIFESTATIONS)));

        s.add(sec("6. Returning Learner (Balik-Aral) and Transferees", "Leave blank if you are a new learner.",
                select("last_grade", "Last Grade Level Completed", "Grade 10", "Grade 9", "Grade 8", "Grade 7"),
                text("last_sy", "Last School Year Completed", "sy").withHint("e.g. 2024-2025"),
                text("last_school", "Last School Attended", "text").full(),
                text("school_id", "School ID", "digits").withLength(6)));

        s.add(sec("7. For Learner in Senior High School", "",
                radio("sem", "Semester", "1ST", "2ND").full(),
                select("track", "Track", "Academic", "TechPro"),
                select("electives", "Electives", ALL_ELECTIVES.toArray(new String[0]))));

        s.add(sec("8. Preferred Learning Modality (if other than face-to-face)", "",
                checks("modal", MODALITIES)));

        s.add(sec("Certification",
                "I certify that the information given is true and correct to the best of my knowledge. "
                        + "I allow the Department of Education to use my child's details to create and/or update "
                        + "the learner profile in the Learner Information System. The information is treated as "
                        + "confidential under the Data Privacy Act of 2012.",
                check("cert", "I AGREE").asRequired().full(),
                text("signer", "Name of Parent / Guardian (typed)", "name").asRequired()));

        return List.copyOf(s);
    }

    private static FormSection sec(String title, String note, Field... fields) {
        return new FormSection(title, note, List.of(fields));
    }

    private static FormSection sec(String title, String note, List<Field> fields) {
        return new FormSection(title, note, fields);
    }

    private static Field text(String name, String label, String rule) {
        return new Field(name, label, Kind.TEXT, rule, false, false, 0, List.of(), "");
    }

    private static Field date(String name, String label) {
        return new Field(name, label, Kind.DATE, "", false, false, 0, List.of(), "");
    }

    private static Field select(String name, String label, String... options) {
        return new Field(name, label, Kind.SELECT, "", false, false, 0, List.of(options), "");
    }

    private static Field radio(String name, String label, String... options) {
        return new Field(name, label, Kind.RADIO, "", false, false, 0, List.of(options), "");
    }

    private static Field check(String name, String label) {
        return new Field(name, label, Kind.CHECK, "", false, false, 0, List.of(), "");
    }

    /** One checkbox per item. Each gets its own name, such as dx0, dx1, so every tick is saved. */
    private static List<Field> checks(String prefix, List<String> items) {
        List<Field> out = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) out.add(check(prefix + i, items.get(i)));
        return out;
    }

    // ---------- reading and checking the answers ----------

    /** Reads the answers from a request, uppercases and cleans them the same way the browser does. */
    public static Map<String, String> read(Function<String, String> param) {
        Map<String, String> answers = new LinkedHashMap<>();
        for (FormSection s : SECTIONS) {
            for (Field f : s.fields()) {
                String raw = Objects.requireNonNullElse(param.apply(f.name()), "").trim();
                String value = switch (f.kind()) {
                    case TEXT -> clean(raw, f.rule());
                    case CHECK -> raw.isEmpty() ? "" : "YES";
                    default -> raw;
                };
                answers.put(f.name(), value);
            }
        }
        if ("YES".equals(answers.get("perm_same"))) {
            for (String part : ADDRESS_PARTS) answers.put("perm_" + part, answers.get("cur_" + part));
        }
        return answers;
    }

    /** Returns the problems to show the enrollee. An empty list means the answers are good. */
    public static List<String> check(Map<String, String> answers) {
        List<String> errors = new ArrayList<>();
        for (FormSection s : SECTIONS) {
            for (Field f : s.fields()) {
                String v = answers.getOrDefault(f.name(), "");
                if (v.isEmpty()) {
                    if (f.required()) {
                        errors.add(f.name().equals("cert")
                                ? "You must agree to the certification."
                                : f.label() + " is required.");
                    }
                    continue;
                }
                if (f.length() > 0 && v.length() != f.length()) {
                    errors.add(f.label() + " must be exactly " + f.length() + " characters.");
                }
                if ((f.kind() == Kind.SELECT || f.kind() == Kind.RADIO) && !f.options().contains(v)) {
                    errors.add("Choose " + f.label() + " from the list.");
                }
                if (f.kind() == Kind.DATE && !isDate(v)) {
                    errors.add(f.label() + " is not a valid date.");
                }
            }
        }
        String track = answers.getOrDefault("track", ""), elective = answers.getOrDefault("electives", "");
        if (!elective.isEmpty() && !electivesFor(track).contains(elective)) {
            errors.add("Choose an elective that belongs to your track.");
        }
        if (!"YES".equals(answers.get("perm_same"))) {
            if (answers.getOrDefault("perm_brgy", "").isEmpty()) errors.add("Permanent address: Barangay is required.");
            if (answers.getOrDefault("perm_city", "").isEmpty()) errors.add("Permanent address: Municipality / City is required.");
            if (answers.getOrDefault("perm_province", "").isEmpty()) errors.add("Permanent address: Province is required.");
        }
        return errors;
    }

    private static boolean isDate(String v) {
        try {
            LocalDate.parse(v);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    /** Uppercases the text, then removes any character the field does not allow. */
    private static String clean(String raw, String rule) {
        String kept = raw.toUpperCase(Locale.ROOT).replaceAll(disallowed(rule), "");
        return kept.replaceAll(" +", " ").trim();
    }

    private static String disallowed(String rule) {
        return switch (rule) {
            case "name" -> "[^A-ZÑ .'\\-]";
            case "text" -> "[^A-ZÑ0-9 .,'()/\\-]";
            case "alnum" -> "[^A-Z0-9]";
            case "digits" -> "[^0-9]";
            case "sy" -> "[^0-9\\-]";
            default -> "";
        };
    }
}
