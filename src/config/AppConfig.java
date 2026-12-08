package config;

/**
 * Settings the app reads when it starts. Secrets come from environment variables,
 * never from this file, so they are not stored in the code or in git.
 */
public final class AppConfig {
    private AppConfig() {}


    /** Supabase Postgres address, for example jdbc:postgresql://<pooler-host>:5432/postgres?sslmode=require */
    public static final String DB_URL = env("DB_URL", "");
    /** The database login the app uses. Its password is in DB_PASSWORD. */
    public static final String DB_USER = env("DB_USER", "app_server");
    public static final String DB_PASSWORD = env("DB_PASSWORD", "");

    /** Port and address. Use HOST=0.0.0.0 only behind HTTPS, when the app is hosted. */
    public static final int PORT = Integer.parseInt(env("PORT", "8080"));
    public static final String HOST = env("HOST", "127.0.0.1");
    public static final int THREADS = 20;   // how many requests can run at once

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
