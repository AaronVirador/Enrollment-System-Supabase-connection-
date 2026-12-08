package ui;

import dao.DocumentDao.Document;
import dao.EnrollmentDao;
import dao.EnrollmentDao.Enrollment;
import model.Section;
import model.User;
import util.Html;

import java.util.List;
import java.util.Optional;

/**
 * Adviser pages: the section search, one section's students, and each student's document form.
 * Edit the text in the blocks below to change what advisers see.
 */
public final class AdviserPage {
    private AdviserPage() {}

    private static final String STYLE = """
        <style>
          .ad-tbl { width: 100%; border-collapse: collapse; background: #fff; }
          .ad-tbl th, .ad-tbl td { text-align: left; padding: 10px 12px; border-top: 1px solid #d5dad7; }
          .ad-tbl tr.sex-boy td { background: #e6f0fa; }
          .ad-tbl tr.sex-girl td { background: #fdeef5; }
          .ad-crumb { background: #e5e7eb; color: #374151; padding: 10px 16px; margin: 0 0 14px; font-size: 15px; }
          .ad-crumb a { color: #1d4f8a; font-weight: 700; text-decoration: none; }
          .ad-crumb a:hover { text-decoration: underline; }
          .ad-crumb a:focus-visible { outline: 2px solid #1d4f8a; outline-offset: 2px; }
          .ad-btn { display: inline-block; background: #1d4f8a; color: #fff; border: 0; padding: 7px 12px; font: inherit; font-size: 13px; font-weight: 700; cursor: pointer; text-decoration: none; }
          .ad-link { color: #1d4f8a; font-weight: 700; }
          .ad-panel { background: #fff; border: 1px solid #d5dad7; margin-bottom: 18px; }
          .ad-sec { background: #0b1d3d; color: #fff; padding: 14px 18px; }
          .ad-big { font-size: 26px; font-weight: 700; letter-spacing: .02em; }
          .ad-pad { padding: 16px 18px; }
          .ad-add { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 16px; }
          .ad-add input { flex: 1; min-width: 220px; padding: 9px; border: 1px solid #b9c1bd; font: inherit; }
          .ad-cards { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
          .ad-card { border: 1px solid #d5dad7; padding: 14px; display: flex; flex-direction: column; gap: 10px; }
          .ad-card.flash { animation: saved-flash 1.2s ease-out .2s both; }
          .ad-card.flash .ad-pill { animation: pill-in .4s ease-out both; }
          .ad-up .ad-btn.ready { animation: pulse 1.6s ease-in-out infinite; }
          .ad-up .ok-chip { font-size: 12px; font-weight: 700; color: #166534; background: #e3f4ea; border-radius: 999px; padding: 3px 10px; animation: fade-in .35s ease-out both; }
          @keyframes saved-flash { from { border-color: #22a55b; box-shadow: 0 0 0 3px rgba(34,165,91,.18); } to { border-color: #d5dad7; box-shadow: 0 0 0 0 rgba(34,165,91,0); } }
          @keyframes pill-in { from { opacity: .2; transform: scale(.9); } to { opacity: 1; transform: none; } }
          @keyframes fade-in { from { opacity: 0; transform: translateY(4px); } to { opacity: 1; transform: none; } }
          @keyframes pulse { 0%, 100% { box-shadow: 0 0 0 0 rgba(29,79,138,.35); } 50% { box-shadow: 0 0 0 6px rgba(29,79,138,0); } }
          @media (prefers-reduced-motion: reduce) { .ad-card.flash, .ad-card.flash .ad-pill, .ad-up .ad-btn.ready, .ad-up .ok-chip { animation: none !important; } }
          .ad-top { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
          .ad-pill { display: inline-block; padding: 3px 9px; font-size: 12px; font-weight: 700; }
          .ad-ok { background: #e8f5ec; color: #135c2e; }
          .ad-miss { background: #fdf1d8; color: #8a5a00; }
          .ad-file { font-size: 13px; color: #5f6b66; }
          .ad-row { display: flex; gap: 8px; flex-wrap: wrap; align-items: center; }
          .ad-up { display: flex; gap: 8px; flex-wrap: wrap; align-items: center; }
          .ad-err { color: #b23b3b; font-weight: 700; }
          .ad-full summary { color: #1d4f8a; font-weight: 700; cursor: pointer; font-size: 13px; }
          .ad-rename { display: flex; gap: 8px; align-items: center; margin-top: 8px; flex-wrap: wrap; }
          .ad-rename label { font-size: 12px; color: #5f6b66; white-space: nowrap; }
          .ad-rename input { flex: 1; min-width: 180px; height: 32px; box-sizing: border-box; padding: 0 10px; border: 1px solid #b9c1bd; font: inherit; font-size: 13px; }
          .ad-rename .ad-btn { height: 32px; padding: 0 14px; }
          .ad-foot { display: flex; justify-content: space-between; align-items: center; border-top: 1px solid #eceff3; padding-top: 10px; }
          .ad-foot form { margin: 0; }
          .ad-del { background: #fff; color: #8a1f17; border: 1px solid #8a1f17; padding: 4px 10px; font: inherit; font-weight: 700; font-size: 12px; cursor: pointer; }
          .ad-del:hover { background: #fde2e0; }
          @media (max-width: 720px) { .ad-cards { grid-template-columns: 1fr; } }
        </style>
        """;

    private static final String DASH_STYLE = """
        <style>
          .dash-head { background: #dddddd; margin: 0 0 12px; padding: 10px 20px; font-size: 13px; font-weight: 700; text-transform: uppercase; letter-spacing: .03em; color: #222; }
          .dash-panel { background: #fff; box-shadow: 0 1px 3px rgba(0,0,0,.08); margin-bottom: 12px; }
          .dash-panel .ph { background: #dddddd; padding: 10px 14px; font-size: 13px; font-weight: 700; text-transform: uppercase; letter-spacing: .03em; }
          .dash-panel .pb { padding: 12px 14px; }
          .dash-search { display: flex; gap: 8px; align-items: center; }
          .dash-search input { flex: 1; padding: 8px 10px; border: 1px solid #c7ccd4; font: inherit; font-size: 13px; }
          .dash-btn { background: #1d4f8a; color: #fff; border: 0; padding: 8px 14px; font: inherit; font-size: 13px; font-weight: 700; cursor: pointer; }
          .dash-count { font-size: 13px; color: #374151; margin: 10px 0 0; }
          .dash-tbl { width: 100%; border-collapse: collapse; font-size: 13px; table-layout: fixed; }
          .dash-tbl th { text-align: left; background: #f3f4f6; padding: 8px; color: #374151; font-weight: 700; }
          .dash-tbl td { padding: 9px 8px; border-bottom: 1px solid #eceff3; }
          .dash-tbl tr:hover td { background: #eef4ff; }
          .dash-chip { display: inline-block; padding: 3px 8px; font-size: 12px; font-weight: 700; }
          .dash-ok { background: #dcf3e0; color: #1d5e2a; }
          .dash-warn { background: #fff4d6; color: #7a5800; }
          .dash-open { color: #1d4f8a; font-weight: 700; text-decoration: none; }
          .dash-open:hover { text-decoration: underline; }
        </style>
        """;

    /** Grade first, then room: numeric rooms in number order (99 before 301), other rooms after them. */
    private static final java.util.Comparator<Section> BY_GRADE_THEN_ROOM = java.util.Comparator
            .comparingInt(Section::gradeLevel)
            .thenComparing((Section s) -> !s.room().matches("\\d{1,9}"))
            .thenComparing(s -> s.room().matches("\\d{1,9}") ? Integer.parseInt(s.room()) : 0)
            .thenComparing(s -> s.room().toLowerCase(java.util.Locale.ROOT));

    public static String render(User user, String query, List<Section> sections) {
        List<Section> sorted = new java.util.ArrayList<>(sections);
        sorted.sort(BY_GRADE_THEN_ROOM);
        String body = DASH_STYLE + """
            <h1 class="dash-head">All sections</h1>
            <div class="dash-panel">
              <div class="ph">Find a section</div>
              <div class="pb">
                <form method="get" action="/adviser" class="dash-search">
                  <input id="q" name="q" type="search" value="%s" placeholder="for example 303, ABM or 11" aria-label="Search section or room number">
                  <button class="dash-btn" type="submit">Search</button>
                </form>
                <p class="dash-count">School year 2026-2027 &middot; Showing %d section(s)</p>
              </div>
            </div>
            %s
            %s
            """.formatted(Html.esc(query), sorted.size(), gradePanel(sorted, 11), gradePanel(sorted, 12));
        return Layout.fullPage("Adviser Dashboard", user, body);
    }

    /** One panel per grade, with only that grade's sections. */
    private static String gradePanel(List<Section> sorted, int grade) {
        StringBuilder rows = new StringBuilder();
        for (Section s : sorted) {
            if (s.gradeLevel() != grade) continue;
            String adviser = s.hasAdviser()
                    ? "<span class=\"dash-chip dash-ok\">" + Html.esc(s.adviser()) + "</span>"
                    : "<span class=\"dash-chip dash-warn\">No adviser yet</span>";
            rows.append("""
                <tr>
                  <td>%s</td>
                  <td>%s</td>
                  <td>%d of %d</td>
                  <td>%s</td>
                  <td><a class="dash-open" href="/adviser/section?id=%d">Open section</a></td>
                </tr>
                """.formatted(Html.esc(s.name()), Html.esc(s.room()),
                    s.enrolled(), s.capacity(), adviser, s.id()));
        }
        if (rows.isEmpty()) rows.append("<tr><td colspan=\"5\">No Grade " + grade + " sections yet.</td></tr>");
        return """
            <div class="dash-panel">
              <div class="ph">Grade %d</div>
              <div class="pb">
                <table class="dash-tbl">
                  <colgroup><col style="width:30%%"><col style="width:12%%"><col style="width:18%%"><col style="width:25%%"><col style="width:15%%"></colgroup>
                  <tr><th>Section</th><th>Room</th><th>Students</th><th>Adviser</th><th></th></tr>
                  %s
                </table>
              </div>
            </div>
            """.formatted(grade, rows);
    }

    public static String renderSection(User user, Section s, List<Enrollment> students) {
        StringBuilder rows = new StringBuilder();
        for (Enrollment e : students.stream().sorted(EnrollmentDao.BY_SEX_THEN_NAME).toList()) {
            rows.append("""
                <tr class="%s">
                  <td>%s</td>
                  <td>%s</td>
                  <td><a class="ad-btn" href="/adviser/student?lrn=%s">Student form</a></td>
                </tr>
                """.formatted(EnrollmentDao.sexRowClass(e), Html.esc(e.lrn()), Html.esc(e.fullName()), Html.esc(e.lrn())));
        }
        if (rows.isEmpty()) rows.append("<tr><td colspan=\"3\">No approved students in this section yet.</td></tr>");
        String label = s.name() + " \u00b7 Room " + s.room() + " \u00b7 Grade " + s.gradeLevel();
        String body = STYLE + """
            <nav class="ad-crumb" aria-label="Breadcrumb"><a href="/adviser">All sections</a> &rsaquo; %s</nav>
            <h1>%s &middot; Room %s &middot; Grade %d</h1>
            <p>Students: %d of %d</p>
            <p>Adviser: %s</p>
            <table class="ad-tbl">
              <tr><th>LRN</th><th>Name</th><th></th></tr>
              %s
            </table>
            """.formatted(Html.esc(label), Html.esc(s.name()), Html.esc(s.room()), s.gradeLevel(),
                s.enrolled(), s.capacity(),
                s.hasAdviser() ? Html.esc(s.adviser()) : "No adviser yet", rows);
        return Layout.fullPage("Section", user, body);
    }

    /** One student's document cards: add a card by name, upload or view a file on each card. */
    /** Grade 11 result card. Shown only while the admin has results marking on for this school year. */
    static String resultPanel(Enrollment e, dao.ResultDao.State state) {
        if (!state.open()) return "";
        boolean passed = "PASSED".equals(state.result()), failed = "DID_NOT_PASS".equals(state.result());
        String badge = passed ? "<span class=\"ad-pill ad-ok\">PASSED</span>"
                : failed ? "<span class=\"ad-pill ad-miss\">DID NOT PASS</span>"
                : "<span class=\"ad-pill\">NOT YET MARKED</span>";
        return """
            <div class="ad-card rp">
              <div class="ad-top"><b>Grade 11 result</b>%s</div>
              <p class="rp-note">Changes are kept in the history.</p>
              <div class="rp-btns">
                <form method="post" action="/adviser/student/result"><input type="hidden" name="lrn" value="%s"><input type="hidden" name="result" value="PASSED"><button class="rp-pass%s" type="submit">Passed</button></form>
                <form method="post" action="/adviser/student/result"><input type="hidden" name="lrn" value="%s"><input type="hidden" name="result" value="DID_NOT_PASS"><button class="rp-fail%s" type="submit">Did not pass</button></form>
              </div>
            </div>
            <style>
              .rp-note { font-size: 13px; color: #374151; margin: 0 0 12px; }
              .rp-btns { display: flex; gap: 10px; flex-wrap: wrap; }
              .rp-btns form { margin: 0; }
              .rp-btns button { height: 36px; padding: 0 16px; font: inherit; font-size: 14px; font-weight: 700; border: 2px solid transparent; cursor: pointer; background: #fff; }
              .rp-pass { color: #1f6b3a; border-color: #1f8a46 !important; }
              .rp-fail { color: #8a2a1e; border-color: #b3412f !important; }
              .rp-pass.on { background: #1f8a46; color: #fff; }
              .rp-fail.on { background: #b3412f; color: #fff; }
            </style>
            """.formatted(badge, Html.esc(e.lrn()), passed ? " on" : "", Html.esc(e.lrn()), failed ? " on" : "");
    }

    public static String studentForm(User user, Enrollment e, Optional<Section> section, List<Document> docs,
                                     dao.ResultDao.State result, String error) {
        StringBuilder cards = new StringBuilder();
        for (Document d : docs) {
            boolean uploaded = d.file() != null;
            boolean linked = !d.link().isEmpty();
            String pillClass = uploaded || linked ? "ad-ok" : "ad-miss";
            String pillText = uploaded ? "UPLOADED" : linked ? "LINKED" : "MISSING";
            String views = (uploaded ? "<a class=\"ad-link\" href=\"/adviser/document?id=" + d.id() + "\" target=\"_blank\">View file</a> " : "")
                    + (linked ? "<a class=\"ad-link\" href=\"" + Html.esc(d.link()) + "\" target=\"_blank\">Open link</a>" : "");
            cards.append("""
                <div class="ad-card">
                  <div class="ad-top"><b>%s</b><span class="ad-pill %s">%s</span></div>
                  <div class="ad-file">%s</div>
                  <div class="ad-row">%s</div>
                  <form class="ad-up" method="post" action="/adviser/student/link">
                    <input type="hidden" name="lrn" value="%s">
                    <input type="hidden" name="doc" value="%d">
                    <input name="link" type="url" placeholder="Paste a link, e.g. Excel or Google Sheets" required>
                    <button class="ad-btn" type="submit">Save link</button>
                  </form>
                  <form class="ad-up" method="post" action="/adviser/student/upload" enctype="multipart/form-data">
                    <input type="hidden" name="lrn" value="%s">
                    <input type="hidden" name="doc" value="%d">
                    <input type="file" name="file" accept=".pdf,.jpg,.jpeg,.png" required>
                    <button class="ad-btn" type="submit">%s</button>
                  </form>
                  <details class="ad-full">
                    <summary>Rename</summary>
                    <form class="ad-rename" method="post" action="/adviser/student/rename">
                      <input type="hidden" name="lrn" value="%s">
                      <input type="hidden" name="doc" value="%d">
                      <label for="rn%d">New name</label>
                      <input id="rn%d" name="name" value="%s" required>
                      <button class="ad-btn" type="submit">Save</button>
                    </form>
                  </details>
                  <div class="ad-foot">
                    <span></span>
                    <form method="post" action="/adviser/student/delete" onsubmit="return confirm('Delete this card? Its file and link will be removed.')">
                      <input type="hidden" name="lrn" value="%s">
                      <input type="hidden" name="doc" value="%d">
                      <button class="ad-del" type="submit">Delete card</button>
                    </form>
                  </div>
                </div>
                """.formatted(Html.esc(d.name()), pillClass, pillText,
                    uploaded ? Html.esc(d.fileName()) : "No file yet", views,
                    Html.esc(e.lrn()), d.id(), Html.esc(e.lrn()), d.id(), uploaded ? "Replace file" : "Upload file",
                    Html.esc(e.lrn()), d.id(), d.id(), d.id(), Html.esc(d.name()),
                    Html.esc(e.lrn()), d.id()));
        }
        String room = section.map(Section::room).orElse("-");
        String crumbLabel = section.map(x -> x.name() + " \u00b7 Room " + x.room()).orElse("Section");
        String body = STYLE + """
            <nav class="ad-crumb" aria-label="Breadcrumb">
              <a href="/adviser">All sections</a> &rsaquo; <a href="/adviser/section?id=%d">%s</a> &rsaquo; Student form
            </nav>
            <div class="ad-panel">
              <div class="ad-sec">
                <div class="ad-big">%s</div>
                <div>LRN %s &middot; %s &middot; %s &middot; %s &middot; Room %s</div>
              </div>
              <div class="ad-pad">
                <form class="ad-add" method="post" action="/adviser/student/add">
                  <input type="hidden" name="lrn" value="%s">
                  <input name="name" placeholder="Document name, e.g. Scholarship certificate" required>
                  <button class="ad-btn" type="submit">+ Add document</button>
                </form>
                %s
                <div class="ad-cards">%s</div>
              </div>
            </div>
            <script>
              (function () {
                document.querySelectorAll('form.ad-up input[name=link]').forEach(function (inp) {
                  var form = inp.form, btn = form.querySelector('button'), chip = null;
                  inp.addEventListener('input', function () {
                    var good = /^https?:\\/\\/\\S+$/.test(inp.value.trim());
                    btn.classList.toggle('ready', good);
                    if (good && !chip) {
                      chip = document.createElement('span');
                      chip.className = 'ok-chip';
                      chip.textContent = '\u2713 Link looks good';
                      form.appendChild(chip);
                    } else if (!good && chip) {
                      chip.remove();
                      chip = null;
                    }
                  });
                });
                var params = new URLSearchParams(location.search);
                var saved = params.get('saved');
                if (saved) {
                  var field = document.querySelector('input[name=doc][value="' + saved + '"]');
                  if (field) field.closest('.ad-card').classList.add('flash');
                  params.delete('saved');
                  history.replaceState(null, '', location.pathname + (params.toString() ? '?' + params : ''));
                }
              })();
            </script>
            """.formatted(e.sectionId(), Html.esc(crumbLabel), Html.esc(e.fullName()), Html.esc(e.lrn()), Html.esc(e.grade()),
                Html.esc(e.track()), Html.esc(e.electives()), Html.esc(room), Html.esc(e.lrn()),
                error.isEmpty() ? "" : "<p class=\"ad-err\">" + Html.esc(error) + "</p>", cards);
        body = body.replace("<div class=\"ad-cards\">", resultPanel(e, result) + "<div class=\"ad-cards\">");
        return Layout.fullPage("Student form", user, body);
    }
}
