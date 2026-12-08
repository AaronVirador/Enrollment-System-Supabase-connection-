package model;

public enum Role {
    ENROLLEE, ADMIN, ADVISER, REGISTRAR;

    /** Where this role goes after logging in. */
    public String home() {
        return switch (this) {
            case ENROLLEE -> "/enrollee";
            case ADMIN -> "/admin";
            case ADVISER -> "/adviser";
            case REGISTRAR -> "/registrar";
        };
    }

    /** Readable name, for example "Admin". */
    public String label() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }
}
