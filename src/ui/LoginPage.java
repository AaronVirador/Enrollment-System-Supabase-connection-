package ui;

import model.Role;
import util.Html;

/**
 * The login screens:
 * - welcome(): step 1, "I'm enrolling" or "I'm school staff"
 * - staffRoles(): step 2 for staff, the admin, adviser and registrar buttons
 * - form(role): the username and password form for one role
 *
 * To change the text on the welcome screen, edit the text in this file.
 */
public final class LoginPage {
    private LoginPage() {}

    /** Step 1: students go straight to the form; staff choose their role on the next step. */
    public static String welcome() {
        return """
            <h2>Welcome</h2>
            <p class="sub">Choose how you want to continue</p>
            <div class="stagger">
              <a class="card" href="/enrollee">
                <span class="ic" style="background:#e3f4ea;color:#15803d" aria-hidden="true">+</span>
                <div class="text"><b>I'm enrolling</b><small>Fill in the enrollment form. No login needed.</small></div>
              </a>
              <a class="card" href="/login?step=staff">
                <span class="ic" style="background:#fdf1d8;color:#a16207" aria-hidden="true">S</span>
                <div class="text"><b>I'm school staff</b><small>Admin, adviser or registrar. Sign in to continue.</small></div>
              </a>
            </div>
            """;
    }

    /** Step 2 for staff: the three staff roles, with a way back to step 1. */
    public static String staffRoles() {
        StringBuilder cards = new StringBuilder();
        for (Role role : new Role[] {Role.ADMIN, Role.ADVISER, Role.REGISTRAR}) {
            cards.append(roleCard(role));
        }
        return """
            <a class="back" href="/login">&larr; Back</a>
            <h2>Staff sign in</h2>
            <p class="sub">Which role do you have?</p>
            <div class="stagger">%s</div>
            """.formatted(cards);
    }

    public static String form(Role role, String error) {
        return form(role, error, 0);
    }

    /** The sign-in form. When lockSeconds is above 0, the lock message shows and Log in is paused. */
    public static String form(Role role, String error, long lockSeconds) {
        boolean locked = lockSeconds > 0;
        String lock = locked
            ? "<div class=\"lock\" role=\"alert\">Too many wrong attempts. Please wait <b id=\"lock-secs\">" + lockSeconds
              + "</b> seconds before trying again.</div>"
            : "";
        return """
            <a class="back" href="/login">&larr; Back to roles</a>
            <h2>%s sign in</h2>
            <p class="sub">Sign in to your %s account.</p>
            <form method="post" action="/login?role=%s">
              <label>Username</label>
              <input name="username" placeholder="Enter your username" required autofocus>
              <label>Password</label>
              <div class="pw">
                <input id="pw" name="password" type="password" placeholder="Enter your password" required>
                <button id="eye" class="eye" type="button" aria-label="Show password" aria-pressed="false">
                  <svg class="on" viewBox="0 0 24 24" aria-hidden="true"><path d="M1 12s4-7 11-7 11 7 11 7-4 7-11 7S1 12 1 12z"/><circle cx="12" cy="12" r="3"/></svg>
                  <svg class="off" viewBox="0 0 24 24" aria-hidden="true"><path d="M1 12s4-7 11-7 11 7 11 7-4 7-11 7S1 12 1 12z"/><circle cx="12" cy="12" r="3"/><path d="M3 3l18 18"/></svg>
                </button>
              </div>
              <p class="error">%s</p>
              %s
              <button id="loginBtn" class="submit" type="submit"%s>Log in</button>
            </form>
            <script>
              (function () {
                var pw = document.getElementById('pw');
                var eye = document.getElementById('eye');
                eye.addEventListener('click', function () {
                  var show = pw.type === 'password';
                  pw.type = show ? 'text' : 'password';
                  eye.setAttribute('aria-pressed', String(show));
                  eye.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
                });
                var secs = document.getElementById('lock-secs');
                if (secs) {
                  var left = parseInt(secs.textContent, 10);
                  var btn = document.getElementById('loginBtn');
                  var box = secs.closest('.lock');
                  var timer = setInterval(function () {
                    left -= 1;
                    secs.textContent = String(left);
                    if (left <= 0) {
                      clearInterval(timer);
                      box.remove();
                      btn.disabled = false;
                    }
                  }, 1000);
                }
              })();
            </script>
            """.formatted(role.label(), role.label().toLowerCase(), role, Html.esc(error), lock, locked ? " disabled" : "");
    }

    /** One clickable role button. Enrollees go straight to their page (no login). */
    private static String roleCard(Role role) {
        String href = role == Role.ENROLLEE ? "/enrollee" : "/login?role=" + role;
        return "<a class=\"card\" href=\"" + href + "\">" + icon(role)
             + "<div class=\"text\"><b>" + role.label() + "</b><small>" + description(role) + "</small></div>"
             + "<svg class=\"chev\" viewBox=\"0 0 24 24\"><path d=\"M9 6l6 6-6 6\"/></svg></a>\n";
    }

    /** The short line under each role's name. Change the words here. */
    private static String description(Role role) {
        return switch (role) {
            case ENROLLEE -> "Submit your enrollment form";
            case ADMIN -> "View enrollment counts and statistics";
            case ADVISER -> "Manage your sections and send documents";
            case REGISTRAR -> "Review enrollments and assign sections";
        };
    }

    /** Round icon in each role's color. Colors come from the school logo. */
    private static String icon(Role role) {
        return switch (role) {
            case ENROLLEE -> "<div class=\"ic\" style=\"background:#e3f2e8\"><svg viewBox='0 0 24 24' style='stroke:#1f8a46'>"
                    + "<circle cx='12' cy='8' r='4'/><path d='M4 21c0-4 4-6 8-6s8 2 8 6'/></svg></div>";
            case ADMIN -> "<div class=\"ic\" style=\"background:#fbf0cf\"><svg viewBox='0 0 24 24' style='stroke:#b7791f'>"
                    + "<path d='M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z'/></svg></div>";
            case ADVISER -> "<div class=\"ic\" style=\"background:#e4edf9\"><svg viewBox='0 0 24 24' style='stroke:#1f5fa8'>"
                    + "<path d='M2 5h7a3 3 0 0 1 3 3v12a2 2 0 0 0-2-2H2z'/><path d='M22 5h-7a3 3 0 0 0-3 3v12a2 2 0 0 1 2-2h8z'/></svg></div>";
            case REGISTRAR -> "<div class=\"ic\" style=\"background:#fbe4e1\"><svg viewBox='0 0 24 24' style='stroke:#c62828'>"
                    + "<rect x='5' y='4' width='14' height='17' rx='2'/><path d='M9 2h6v4H9zM8 12h8M8 16h5'/></svg></div>";
        };
    }
}
