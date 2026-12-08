package web;

import com.sun.net.httpserver.HttpExchange;
import model.User;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Wraps one request and its response with simple helper methods. */
public final class Ctx {
    private final HttpExchange exchange;
    private final Map<String, String> params;
    private final User user;
    private final String sessionToken;
    private final byte[] body;
    private final String contentType;

    Ctx(HttpExchange exchange, Map<String, String> params, User user, String sessionToken,
        byte[] body, String contentType) {
        this.exchange = exchange;
        this.params = params;
        this.user = user;
        this.sessionToken = sessionToken;
        this.body = body;
        this.contentType = contentType;
    }

    /** The uploaded fields and files of a multipart/form-data request. */
    public util.Multipart multipart() { return util.Multipart.parse(contentType, body); }

    public String param(String name) { return params.getOrDefault(name, ""); }
    public User user() { return user; }
    public String sessionToken() { return sessionToken; }

    public void html(int status, String body) throws IOException {
        send(status, "text/html; charset=UTF-8", body.getBytes(StandardCharsets.UTF_8));
    }

    public void redirect(String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    public void setSessionCookie(String token) {
        exchange.getResponseHeaders().add("Set-Cookie",
                "SID=" + token + "; Path=/; HttpOnly; SameSite=Strict");
    }

    public void clearSessionCookie() {
        exchange.getResponseHeaders().add("Set-Cookie",
                "SID=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict");
    }

    public void send(int status, String contentType, byte[] bytes) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    // ---- helpers used by Router ----

    static Map<String, String> parseUrlEncoded(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) return map;
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            String key = eq >= 0 ? pair.substring(0, eq) : pair;
            String value = eq >= 0 ? pair.substring(eq + 1) : "";
            map.put(decode(key), decode(value));
        }
        return map;
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    static byte[] readBytes(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            return in.readAllBytes();
        }
    }

    static String cookie(HttpExchange ex, String name) {
        String header = ex.getRequestHeaders().getFirst("Cookie");
        if (header == null) return null;
        for (String part : header.split(";")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length == 2 && kv[0].equals(name)) return kv[1];
        }
        return null;
    }
}
