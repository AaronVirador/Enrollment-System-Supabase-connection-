package ui;

import model.User;
import util.Html;

/**
 * The outer shell of every page.
 * appPage  = the header bar + white box (dashboards). Styles: assets/app.css
 * authPage = the split screen (login). Styles: assets/login.css
 */
public final class Layout {
    private Layout() {}

    /** Normal page: the content sits in a centred white box. */
    public static String appPage(String title, User user, String body) {
        return page(title, user, body, "");
    }

    /** Full-screen page: the content fills the window (dashboards). */
    public static String fullPage(String title, User user, String body) {
        return page(title, user, body, "wide");
    }

    private static String page(String title, User user, String body, String mainClass) {
        // The right side shows the role. Signed-in users also get a Log out button.
        String role = user == null ? "Enrollee" : user.role().label();
        // Signed-in users get a role menu. Log out asks first, in a dialog.
        // Enrollees are not signed in: the menu only offers a way back to the login screen.
        String account = user == null ? """
                <div class="user-menu">
                  <button type="button" class="role-btn" aria-haspopup="true" aria-expanded="false" aria-controls="user-menu-panel">Role: <b>%s</b> &#9662;</button>
                  <div class="menu" id="user-menu-panel" hidden>
                    <p>Filling in the form as <b>%s</b></p>
                    <a class="menu-login" href="/login">Back to login</a>
                  </div>
                </div>
                <script>
                  (function () {
                    var btn = document.querySelector('.role-btn');
                    var menu = document.getElementById('user-menu-panel');
                    btn.addEventListener('click', function () {
                      var open = menu.hidden;
                      menu.hidden = !open;
                      btn.setAttribute('aria-expanded', String(open));
                    });
                    document.addEventListener('click', function (e) {
                      if (!e.target.closest('.user-menu')) { menu.hidden = true; btn.setAttribute('aria-expanded', 'false'); }
                    });
                  })();
                </script>
                """.formatted(Html.esc(role), Html.esc(role)) : """
                <div class="user-menu">
                  <button type="button" class="role-btn" aria-haspopup="true" aria-expanded="false" aria-controls="user-menu-panel">Role: <b>%s</b> &#9662;</button>
                  <div class="menu" id="user-menu-panel" hidden>
                    <p>Signed in as <b>%s</b></p>
                    <button type="button" class="menu-logout" id="logout-open">Log out</button>
                  </div>
                </div>
                <dialog id="logout-dialog" aria-labelledby="logout-title">
                  <h3 id="logout-title">Log out?</h3>
                  <p>Do you really want to log out?</p>
                  <div class="dialog-actions">
                    <button type="button" class="dialog-cancel" id="logout-cancel">Cancel</button>
                    <form method="post" action="/logout"><button type="submit" class="dialog-logout">Log out</button></form>
                  </div>
                </dialog>
                <script>
                  (function () {
                    var btn = document.querySelector('.role-btn');
                    var menu = document.getElementById('user-menu-panel');
                    var dialog = document.getElementById('logout-dialog');
                    function closeMenu() { menu.hidden = true; btn.setAttribute('aria-expanded', 'false'); }
                    btn.addEventListener('click', function () {
                      var open = menu.hidden;
                      menu.hidden = !open;
                      btn.setAttribute('aria-expanded', String(open));
                    });
                    document.addEventListener('click', function (e) {
                      if (!e.target.closest('.user-menu')) closeMenu();
                    });
                    document.addEventListener('keydown', function (e) {
                      if (e.key === 'Escape') { closeMenu(); btn.focus(); }
                    });
                    document.getElementById('logout-open').addEventListener('click', function () {
                      closeMenu();
                      dialog.showModal();
                    });
                    document.getElementById('logout-cancel').addEventListener('click', function () {
                      dialog.close();
                    });
                  })();
                </script>
                """.formatted(Html.esc(role), Html.esc(role));
        String header = """
            <header class="site">
              <div class="brand">
                <img src="/assets/logo.png" alt="School logo">
                <div>
                  <div class="name">ENROLLMENT SYSTEM</div>
                  <div class="school">Dasmarinas East Integrated High School</div>
                </div>
              </div>
              <div class="right">
                %s
              </div>
            </header>
            """.formatted(account);
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <title>%s - Enrollment System</title>
              <link href="https://fonts.googleapis.com/css2?family=Bebas+Neue&display=swap" rel="stylesheet">
              <link rel="stylesheet" href="/assets/app.css">
            </head>
            <body>
              %s
              <main class=\"%s\">%s</main>
            </body>
            </html>
            """.formatted(Html.esc(title), header, mainClass, body);
    }

    public static String authPage(String title, String rightContent) {
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <title>%s - Enrollment System</title>
              <link href="https://fonts.googleapis.com/css2?family=Bebas+Neue&family=Inter:wght@300;400;600;700;800&display=swap" rel="stylesheet">
              <link rel="stylesheet" href="/assets/login.css">
            </head>
            <body class="auth">
              <section class="left">
                <img class="logo" src="/assets/logo.png" alt="Dasmariñas East Integrated High School logo">
                <div class="titleblock">
                  <h1 class="title">DASMARIÑAS EAST<br>INTEGRATED HIGH SCHOOL</h1>
                  <p class="subtitle">Enrollment System</p>
                </div>
              </section>
              <section class="right">%s</section>
            </body>
            </html>
            """.formatted(Html.esc(title), rightContent);
    }
}
