package model;

/** A signed-in staff member. id is the database account id. */
public record User(String id, String username, String fullName, Role role) {}
