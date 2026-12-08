package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import model.Role;
import model.User;
import ui.Layout;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Matches URLs to handlers, serves files from assets/, and checks roles before running a handler. */
public final class Router implements HttpHandler {

    private record Route(String method, String path, List<Role> roles, Handler handler) {}

    private final List<Route> routes = new ArrayList<>();
    private final Sessions sessions;

    public Router(Sessions sessions) {
        this.sessions = sessions;
    }

    /** Public route if no roles are given; otherwise only those roles may open it. */
    public void get(String path, Handler handler, Role... roles) {
        routes.add(new Route("GET", path, List.of(roles), handler));
    }

    public void post(String path, Handler handler, Role... roles) {
        routes.add(new Route("POST", path, List.of(roles), handler));
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        try {
            String method = ex.getRequestMethod();
            String path = ex.getRequestURI().getPath();

            // Any file inside the assets folder (CSS, images) is served automatically.
            if ("GET".equals(method) && path.startsWith("/assets/")) {
                serveAsset(ex, path.substring("/assets/".length()));
                return;
            }

            Map<String, String> params = new HashMap<>(Ctx.parseUrlEncoded(ex.getRequestURI().getRawQuery()));
            boolean post = "POST".equalsIgnoreCase(method);
            byte[] body = post ? Ctx.readBytes(ex) : new byte[0];
            String contentType = ex.getRequestHeaders().getFirst("Content-Type");
            boolean upload = contentType != null && contentType.startsWith("multipart/form-data");
            if (post && !upload) {
                params.putAll(Ctx.parseUrlEncoded(new String(body, StandardCharsets.UTF_8)));
            }

            String token = Ctx.cookie(ex, "SID");
            User user = sessions.get(token);
            Ctx ctx = new Ctx(ex, params, user, token, body, contentType);

            Route route = find(method, path);
            if (route == null) {
                ctx.html(404, Layout.appPage("Not found", user, "<h1>Page not found</h1>"));
                return;
            }

            if (!route.roles().isEmpty()) {
                if (user == null) {
                    ctx.redirect("/login");
                    return;
                }
                if (!route.roles().contains(user.role())) {
                    ctx.html(403, Layout.appPage("Forbidden", user,
                            "<h1>Access denied</h1><p>Your account cannot open this page.</p>"));
                    return;
                }
            }

            route.handler().handle(ctx);
        } catch (Exception e) {
            e.printStackTrace();
            sendPlain(ex, 500, "Internal server error. Check the terminal for details.");
        }
    }

    private Route find(String method, String path) {
        for (Route r : routes) {
            if (r.method().equals(method) && r.path().equals(path)) return r;
        }
        return null;
    }

    /** Sends a file from the assets folder. Refuses paths that leave that folder. */
    private void serveAsset(HttpExchange ex, String name) throws IOException {
        Path dir = Path.of("assets").toAbsolutePath().normalize();
        Path file = dir.resolve(name).normalize();
        if (!file.startsWith(dir) || !Files.isRegularFile(file)) {
            sendPlain(ex, 404, "Not found");
            return;
        }
        byte[] bytes = Files.readAllBytes(file);
        ex.getResponseHeaders().set("Content-Type", contentType(file.getFileName().toString()));
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String contentType(String name) {
        if (name.endsWith(".css")) return "text/css; charset=UTF-8";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        return "application/octet-stream";
    }

    private void sendPlain(HttpExchange ex, int status, String message) {
        try {
            byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
            ex.sendResponseHeaders(status, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        } catch (IOException ignored) {
            // response was already started; nothing more to send
        }
    }
}
