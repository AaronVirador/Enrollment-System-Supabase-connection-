package web;

import dao.UserDao;
import model.Role;
import model.User;
import ui.Layout;
import ui.LoginPage;

import java.util.Locale;
import java.util.Optional;

/** Login logic: checks the username, password, and role, then starts a session. */
public final class AuthHandlers {
    private final UserDao users;
    private final Sessions sessions;
    private final LoginLimiter limiter = new LoginLimiter();

    public AuthHandlers(UserDao users, Sessions sessions) {
        this.users = users;
        this.sessions = sessions;
    }

    public void loginPage(Ctx c) throws Exception {
        if (c.user() != null) {
            c.redirect(c.user().role().home());
            return;
        }
        Role role = roleParam(c);
        String right = role != null ? LoginPage.form(role, "")
            : "staff".equals(c.param("step")) ? LoginPage.staffRoles() : LoginPage.welcome();
        c.html(200, Layout.authPage("Login", right));
    }

    public void loginSubmit(Ctx c) throws Exception {
        Role role = roleParam(c);
        if (role == null) {
            c.redirect("/login");
            return;
        }

        String username = c.param("username").trim().toLowerCase(Locale.ROOT);
        String password = c.param("password");
        String key = username + "|" + role;

        int wait = limiter.secondsLeft(key);
        if (wait > 0) {
            users.recordLogin(username, "LOCKED");
            c.html(429, Layout.authPage("Login", LoginPage.form(role, "", wait)));
            return;
        }

        Optional<User> found = users.authenticate(username, password);
        if (found.isEmpty()) {
            users.recordLogin(username, "WRONG_PASSWORD");
            if (limiter.failed(key)) {
                c.html(429, Layout.authPage("Login", LoginPage.form(role, "", LoginLimiter.LOCK_MILLIS / 1000)));
            } else {
                c.html(401, Layout.authPage("Login", LoginPage.form(role, "Invalid username or password.")));
            }
            return;
        }
        limiter.succeeded(key);
        if (found.get().role() != role) {
            users.recordLogin(username, "WRONG_ROLE");
            c.html(403, Layout.authPage("Login", LoginPage.form(role, "This account is not a " + role.label() + " account.")));
            return;
        }

        users.recordLogin(username, "SUCCESS");
        String token = sessions.create(found.get());
        c.setSessionCookie(token);
        c.redirect(role.home());
    }

    public void logout(Ctx c) throws Exception {
        sessions.remove(c.sessionToken());
        c.clearSessionCookie();
        c.redirect("/login");
    }

    private static Role roleParam(Ctx c) {
        try {
            return Role.valueOf(c.param("role"));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
