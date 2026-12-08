package dao;

import model.EnrolleeForm;
import model.Section;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Sections and their advisers.
 * shortcut: sections live in memory with sample data, so changes are lost when the program stops;
 * move these to the database table once the database owns this data.
 */
public final class SectionDao {
    private SectionDao() {}

    private static final List<Section> SECTIONS = new ArrayList<>(List.of(
            new Section(1, 11, "303", "ABM", 40, 0, "Adviser One"),
            new Section(2, 11, "304", "Computer Programming", 40, 0, "Adviser Two"),
            new Section(3, 11, "301", "Biology", 40, 0, "Adviser Three"),
            new Section(4, 11, "305", "Cookery", 40, 0, ""),
            new Section(5, 12, "403", "ABM", 40, 0, "Adviser Four"),
            new Section(6, 12, "406", "Drafting", 40, 0, "")));

    public static synchronized List<Section> all() {
        return List.copyOf(SECTIONS);
    }

    /** Matches the room, the section name or the grade, ignoring capitals. Empty search returns all. */
    public static synchronized List<Section> search(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return List.copyOf(SECTIONS);
        return SECTIONS.stream().filter(s -> matches(s, q)).toList();
    }

    private static boolean matches(Section s, String q) {
        return s.room().toLowerCase(Locale.ROOT).contains(q)
                || s.name().toLowerCase(Locale.ROOT).contains(q)
                || ("grade " + s.gradeLevel()).contains(q);
    }

    public static synchronized Optional<Section> find(int id) {
        return SECTIONS.stream().filter(s -> s.id() == id).findFirst();
    }

    /**
     * Sets the adviser of a section from a typed name. An empty name removes the adviser.
     * Returns null when saved, or the message to show when the name already has an advisory.
     */
    public static synchronized String assign(int id, String typed) {
        String name = typed == null ? "" : typed.trim().replaceAll(" +", " ");
        int index = -1;
        for (int i = 0; i < SECTIONS.size(); i++) {
            if (SECTIONS.get(i).id() == id) index = i;
        }
        if (index < 0) return "That section was not found.";

        if (!name.isEmpty()) {
            for (Section s : SECTIONS) {
                if (s.id() != id && s.adviser().equalsIgnoreCase(name)) {
                    return "This name already has an advisory: " + where(s) + ".";
                }
            }
        }
        Section s = SECTIONS.get(index);
        SECTIONS.set(index, new Section(s.id(), s.gradeLevel(), s.room(), s.name(),
                s.capacity(), s.enrolled(), name));
        return null;
    }

    /** Puts one student in the section whose name matches their electives, if it has a free seat. Returns the section id or -1. */
    public static synchronized int placeStudent(int grade, String electives) {
        for (int i = 0; i < SECTIONS.size(); i++) {
            Section s = SECTIONS.get(i);
            if (s.gradeLevel() == grade && s.name().equals(electives) && s.enrolled() < s.capacity()) {
                SECTIONS.set(i, new Section(s.id(), s.gradeLevel(), s.room(), s.name(),
                        s.capacity(), s.enrolled() + 1, s.adviser()));
                return s.id();
            }
        }
        return -1;
    }

    /**
     * Adds a section for one grade and electives. Returns null when saved, or the reason it was refused.
     * The track follows the electives.
     */
    public static synchronized String create(int grade, String room, String electives, int capacity) {
        String r = room == null ? "" : room.trim();
        if (grade != 11 && grade != 12) return "Choose Grade 11 or Grade 12.";
        if (r.isEmpty()) return "Type a room number.";
        if (capacity < 1 || capacity > 100) return "Seating capacity must be between 1 and 100.";
        boolean known = EnrolleeForm.ELECTIVES_BY_TRACK.values().stream().anyMatch(list -> list.contains(electives));
        if (!known) return "Choose the electives for this section.";
        for (Section s : SECTIONS) {
            if (s.room().equalsIgnoreCase(r)) return "Room " + r + " is already used by " + where(s) + ".";
        }
        int id = SECTIONS.stream().mapToInt(Section::id).max().orElse(0) + 1;
        SECTIONS.add(new Section(id, grade, r, electives, capacity, 0, ""));
        return null;
    }

    /** Removes a section. Returns null when removed, or the reason it was refused. Students are checked by the caller. */
    public static synchronized String remove(int id) {
        for (int i = 0; i < SECTIONS.size(); i++) {
            if (SECTIONS.get(i).id() == id) {
                SECTIONS.remove(i);
                return null;
            }
        }
        return "That section was not found.";
    }

    /** "Grade 11 · ABM · Room 303" */
    public static String where(Section s) {
        return "Grade " + s.gradeLevel() + " · " + s.name() + " · Room " + s.room();
    }
}
