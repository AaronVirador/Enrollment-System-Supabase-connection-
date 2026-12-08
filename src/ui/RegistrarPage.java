package ui;

import dao.EnrollmentDao;
import dao.DocumentDao.Document;
import dao.EnrollmentDao.Enrollment;
import model.Section;
import model.User;
import util.Html;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Registrar page: check each submitted form's requirements, then mark it complete or incomplete.
 * Edit the labels and the sidebar links below to change what registrars see.
 */
public final class RegistrarPage {
    private RegistrarPage() {}

    public static String render(User user, List<Enrollment> enrollments, Optional<Enrollment> selected, String error) {
        long waiting = count(enrollments, "PENDING"), complete = count(enrollments, "WAITLISTED"),
             incomplete = count(enrollments, "INCOMPLETE"), approved = count(enrollments, "APPROVED");

        StringBuilder rows = new StringBuilder();
        for (Enrollment e : enrollments) {
            if ("APPROVED".equals(e.status())) continue;
            boolean sel = selected.isPresent() && selected.get().reference().equals(e.reference());
            rows.append("""
                <tr class="%s"><td>%s</td><td>%s</td><td><span class="chip %s">%s</span></td>
                <td><a class="link" href="/registrar?ref=%s">Open</a></td></tr>
                """.formatted(sel ? "sel" : "", Html.esc(e.lrn()), Html.esc(e.fullName()),
                    chipClass(e.status()), chipLabel(e.status()), Html.esc(e.reference())));
        }
        if (rows.isEmpty()) rows.append("<tr><td colspan=\"4\">No submitted forms yet.</td></tr>");

        String detail = selected.map(RegistrarPage::detail)
                .orElse("<p class=\"empty\">Choose a form on the left to check its requirements.</p>");

        String inner = """
            <h2 class="page-head">Requirements Check</h2>
            %s
            <div class="stats">
              <div class="stat"><b>%d</b><span>Waiting for check</span></div>
              <div class="stat"><b>%d</b><span>Waitlisted</span></div>
              <div class="stat"><b>%d</b><span>Marked incomplete</span></div>
              <div class="stat"><b>%d</b><span>Placed</span></div>
            </div>
            <div class="cols">
              <div class="panel list">
                <div class="ph">Submitted forms</div>
                <div class="pb">
                  <table>
                    <tr><th>LRN</th><th>Name</th><th>Status</th><th></th></tr>
                    %s
                  </table>
                </div>
              </div>
              <div class="panel detail">
                <div class="ph">Check requirements</div>
                <div class="pb">%s</div>
              </div>
            </div>
            """.formatted(error.isEmpty() ? "" : "<p class=\"banner\">" + Html.esc(error) + "</p>",
                waiting, complete, incomplete, approved, rows, detail);
        return Layout.fullPage("Requirements Check", user, shell("requirements", inner));
    }

    /** Every section with its student count and adviser. Read only. */
    public static String sections(User user, List<Section> sections) {
        StringBuilder rows = new StringBuilder();
        for (Section s : sections) {
            rows.append("""
                <tr><td>Grade %d</td><td>%s</td><td>%s</td><td>%d of %d</td><td>%s</td>
                <td><a class="open-btn" href="/registrar/section?id=%d">Open section</a></td></tr>
                """.formatted(s.gradeLevel(), Html.esc(s.name()), Html.esc(s.room()),
                    s.enrolled(), s.capacity(),
                    s.hasAdviser() ? Html.esc(s.adviser()) : "No adviser yet", s.id()));
        }
        if (rows.isEmpty()) rows.append("<tr><td colspan=\"6\">No sections yet.</td></tr>");
        String inner = """
            <h2 class="page-head">All Sections</h2>
            <div class="panel">
              <div class="ph">Sections</div>
              <div class="pb">
                <table>
                  <tr><th>Grade</th><th>Section</th><th>Room</th><th>Students</th><th>Adviser</th><th></th></tr>
                  %s
                </table>
              </div>
            </div>
            """.formatted(rows);
        return Layout.fullPage("All Sections", user, shell("sections", inner));
    }

    /** One section's approved students, each with a link to their documents. Read only. */
    public static String section(User user, Section s, List<Enrollment> students) {
        StringBuilder rows = new StringBuilder();
        for (Enrollment e : students.stream().sorted(EnrollmentDao.BY_SEX_THEN_NAME).toList()) {
            rows.append("""
                <tr class="%s"><td>%s</td><td>%s</td><td><a class="open-btn" href="/registrar/documents?lrn=%s">Documents</a></td></tr>
                """.formatted(EnrollmentDao.sexRowClass(e), Html.esc(e.lrn()), Html.esc(e.fullName()), Html.esc(e.lrn())));
        }
        if (rows.isEmpty()) rows.append("<tr><td colspan=\"3\">No approved students in this section yet.</td></tr>");
        String label = s.name() + " \u00b7 Room " + s.room();
        String inner = """
            <h2 class="page-head">%s &middot; Grade %d</h2>
            <nav class="crumb"><a href="/registrar/sections">All Sections</a> &rsaquo; %s</nav>
            <div class="panel">
              <div class="ph">Students: %d of %d</div>
              <div class="pb">
                <table>
                  <tr><th>LRN</th><th>Name</th><th></th></tr>
                  %s
                </table>
              </div>
            </div>
            """.formatted(Html.esc(label), s.gradeLevel(), Html.esc(label),
                s.enrolled(), s.capacity(), rows);
        return Layout.fullPage("Section", user, shell("sections", inner));
    }

    /** One student's documents as the adviser left them. Files and links open, nothing can be changed here. */
    public static String documents(User user, Optional<Section> section, Enrollment e, List<Document> docs) {
        StringBuilder cards = new StringBuilder();
        for (Document d : docs) {
            boolean uploaded = d.file() != null;
            boolean linked = !d.link().isEmpty();
            String chip = uploaded || linked ? "<span class=\"chip c-ok\">" + (uploaded ? "Uploaded" : "Linked") + "</span>"
                    : "<span class=\"chip c-bad\">Missing</span>";
            String sub = uploaded ? Html.esc(d.fileName()) : linked ? "Shared link" : "Nothing added yet";
            String links = (uploaded ? "<a class=\"link\" href=\"/registrar/document?id=" + d.id() + "\" target=\"_blank\">View file</a>" : "")
                    + (linked ? "<a class=\"link\" href=\"" + Html.esc(d.link()) + "\" target=\"_blank\" rel=\"noopener\">Open link</a>" : "");
            cards.append("""
                <div class="doc"><div class="top"><div><b>%s</b><div class="sub">%s</div></div>%s</div>
                <div class="links">%s</div></div>
                """.formatted(Html.esc(d.name()), sub, chip, links));
        }
        if (cards.isEmpty()) cards.append("<p class=\"empty\">No documents yet.</p>");
        String crumb = section.map(x -> "<a href=\"/registrar/sections\">All Sections</a> &rsaquo; "
                + "<a href=\"/registrar/section?id=" + x.id() + "\">" + Html.esc(x.name() + " \u00b7 Room " + x.room())
                + "</a> &rsaquo; " + Html.esc(e.fullName()))
                .orElse("<a href=\"/registrar/sections\">All Sections</a> &rsaquo; " + Html.esc(e.fullName()));
        String inner = """
            <h2 class="page-head">Documents</h2>
            <nav class="crumb">%s</nav>
            <div class="panel">
              <div class="ph">Documents from the adviser</div>
              <div class="pb">%s</div>
            </div>
            """.formatted(crumb, cards);
        return Layout.fullPage("Documents", user, shell("sections", inner));
    }

    /** The sidebar and the main area that every registrar page shares. */
    private static String shell(String active, String inner) {
        return STYLE + """
            <div class="reg-shell">
              <aside>
                <a href="/registrar" class="%s">Requirements Check</a>
                <a href="/registrar/sections" class="%s">All Sections</a>
              </aside>
              <section class="reg-main">%s</section>
            </div>
            """.formatted("requirements".equals(active) ? "on" : "", "sections".equals(active) ? "on" : "", inner);
    }

    private static String detail(Enrollment e) {
        Set<String> received = EnrollmentDao.received(e.reference());
        StringBuilder reqs = new StringBuilder();
        List<String> all = EnrollmentDao.REQUIREMENTS;
        for (int i = 0; i < all.size(); i++) {
            boolean ticked = received.contains(all.get(i));
            reqs.append("""
                <label class="req"><input type="checkbox" name="req%d" value="on"%s><span class="grow">%s</span></label>
                """.formatted(i, ticked ? " checked" : "", Html.esc(all.get(i))));
        }
        return """
            <div class="who">%s</div>
            <div class="sub">LRN %s &middot; %s &middot; %s &middot; %s</div>
            <form method="post" action="/registrar/check">
              <input type="hidden" name="ref" value="%s">
              <h3>Requirements</h3>
              %s
              <h3>Reason (needed if incomplete)</h3>
              <input class="txt" type="text" name="reason" value="%s" placeholder="For example: PSA certificate missing">
              <div class="btns">
                <button class="btn btn-ok" type="submit" name="decision" value="complete">Mark complete</button>
                <button class="btn btn-no" type="submit" name="decision" value="incomplete">Mark incomplete</button>
              </div>
            </form>
            <p class="note">Mark complete places the student in a section with a seat, or waitlists them if it is full. Every requirement must be ticked.</p>
            """.formatted(Html.esc(e.fullName()), Html.esc(e.lrn()), Html.esc(e.grade()),
                Html.esc(e.track()), Html.esc(e.electives()), Html.esc(e.reference()), reqs,
                Html.esc(EnrollmentDao.reason(e.reference())));
    }

    private static long count(List<Enrollment> enrollments, String status) {
        return enrollments.stream().filter(e -> status.equals(e.status())).count();
    }

    private static String chipClass(String status) {
        return switch (status) {
            case "WAITLISTED" -> "c-hold";
            case "INCOMPLETE" -> "c-bad";
            default -> "c-wait";
        };
    }

    private static String chipLabel(String status) {
        return switch (status) {
            case "WAITLISTED" -> "Waitlisted";
            case "INCOMPLETE" -> "Incomplete";
            default -> "Waiting";
        };
    }

    private static final String STYLE = """
        <style>
          .reg-shell { display: grid; grid-template-columns: 200px 1fr; min-height: calc(100vh - 92px); background: #fff; margin: 0 -20px; }
          .reg-shell aside { background: #01173d; padding: 14px 0; }
          .reg-shell aside a { display: block; padding: 10px 18px; color: #dbe4f3; text-decoration: none; font-size: 16px; }
          .reg-shell aside a.on { background: #1f4e79; color: #fff; font-weight: 700; border-left: 4px solid #6ee7b7; padding-left: 14px; }
          .reg-main { padding: 0 14px 14px; background: #f4f6f9; min-width: 0; display: flex; flex-direction: column; gap: 12px; }
          .page-head { background: #dddddd; color: #222; padding: 10px 14px; margin: 0; font-size: 13px; font-weight: 700; text-transform: uppercase; letter-spacing: .02em; }
          .banner { background: #fde2e0; color: #8a1f17; padding: 10px 14px; margin: 0; font-weight: 700; }
          .stats { display: flex; gap: 12px; }
          .stat { flex: 1; background: #fff; padding: 10px 14px; box-shadow: 0 1px 3px rgba(0,0,0,.08); }
          .stat b { font-size: 22px; display: block; }
          .stat span { font-size: 12px; color: #6b7280; text-transform: uppercase; letter-spacing: .03em; }
          .cols { display: flex; gap: 12px; flex: 1; min-height: 0; }
          .panel { background: #fff; box-shadow: 0 1px 3px rgba(0,0,0,.08); display: flex; flex-direction: column; min-height: 0; }
          .panel .ph { background: #dddddd; padding: 10px 14px; font-size: 13px; font-weight: 700; text-transform: uppercase; letter-spacing: .03em; }
          .panel .pb { padding: 12px 14px; overflow: auto; }
          .list { flex: 1.1; }
          .detail { flex: 1; }
          table { width: 100%; border-collapse: collapse; font-size: 13px; }
          th { text-align: left; background: #f3f4f6; padding: 8px; font-weight: 700; color: #374151; }
          tr.sex-boy td { background: #e6f0fa; }
          tr.sex-girl td { background: #fdeef5; }
          td { padding: 9px 8px; border-bottom: 1px solid #eceff3; }
          tr.sel td { background: #eef4ff; }
          .chip { display: inline-block; padding: 3px 8px; font-size: 12px; font-weight: 700; }
          .c-wait { background: #fff4d6; color: #7a5800; }
          .c-ok { background: #dcf3e0; color: #1d5e2a; }
          .c-bad { background: #fde2e0; color: #8a1f17; }
          .c-hold { background: #e4ebf6; color: #01173d; }
          .link { color: #1e4e79; font-weight: 700; text-decoration: none; }
          .who { font-size: 14px; font-weight: 700; margin-bottom: 4px; }
          .sub { font-size: 12px; color: #6b7280; margin-bottom: 10px; }
          .req { display: flex; align-items: center; gap: 10px; padding: 9px 0; border-bottom: 1px solid #eceff3; font-size: 14px; }
          .req input { width: 18px; height: 18px; margin: 0; }
          .grow { flex: 1; }
          h3 { font-size: 13px; margin: 16px 0 8px; text-transform: uppercase; letter-spacing: .03em; color: #374151; }
          .txt { font: inherit; font-size: 13px; padding: 6px 8px; border: 1px solid #c7ccd4; width: 100%; box-sizing: border-box; }
          .btns { display: flex; gap: 10px; margin-top: 16px; }
          .btn { border: none; padding: 10px 16px; font-weight: 700; font-size: 14px; color: #fff; cursor: pointer; }
          .btn-ok { background: #1d5e2a; }
          .btn-no { background: #8a1f17; }
          .note { font-size: 12px; color: #6b7280; margin-top: 12px; }
          .empty { color: #6b7280; }
          .reg-main .panel .pb { max-height: 340px; }
          .open-btn { display: inline-block; background: #1d4f8a; color: #fff; padding: 7px 12px; font-weight: 700; font-size: 13px; text-decoration: none; }
          .crumb { background: #e5e7eb; color: #374151; padding: 10px 16px; font-size: 15px; }
          .crumb a { color: #1d4f8a; font-weight: 700; text-decoration: none; }
          .crumb a:hover { text-decoration: underline; }
          .doc { border: 1px solid #d5dad7; padding: 12px 14px; margin-bottom: 10px; }
          .doc .top { display: flex; justify-content: space-between; align-items: center; gap: 10px; }
          .doc .sub { font-size: 13px; color: #5f6b66; margin-top: 4px; }
          .doc .links { margin-top: 8px; }
          .doc .links a { margin-right: 14px; }
        </style>
        """;
}
