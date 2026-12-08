package model;

/**
 * One class section. adviser is "" when no adviser is assigned yet.
 * Example: new Section(1, 11, "303", "ABM", 40, 40, "Adviser One").
 */
public record Section(int id, int gradeLevel, String room, String name,
                      int capacity, int enrolled, String adviser) {

    public boolean hasAdviser() {
        return !adviser.isEmpty();
    }
}
