package ui;

import dao.EnrollmentDao;
import dao.EnrollmentDao.Enrollment;
import dao.SchoolYearDao;
import dao.SectionDao;
import model.EnrolleeForm;
import model.Section;
import model.User;
import util.Html;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * The admin pages: a sidebar, the dashboard, and adviser management.
 * Beginner tip: the four number cards are built in dashboard(); the sidebar links are in shell().
 */
public final class AdminPage {
    private AdminPage() {}

    private static final String DEFAULT_YEAR = "2026-2027";

    /** The landing page: number cards, enrollees per school year, and program statistics. */
    public static String dashboard(User user, List<Enrollment> enrollments, List<Section> sections,
                                   String schoolYear, String query) {
        // Only placed students count as students; everyone else is still pending.
        long students = enrollments.stream().filter(e -> e.status().equals("APPROVED")).count();
        long pending = enrollments.size() - students;
        long advisers = sections.stream().filter(Section::hasAdviser).count();
        String year = schoolYear == null || schoolYear.isEmpty() ? DEFAULT_YEAR : schoolYear;

        // Enrollees per school year, in order, for the line graph.
        Map<String, Integer> perYear = new TreeMap<>();
        for (Enrollment e : enrollments) perYear.merge(e.schoolYear(), 1, Integer::sum);
        if (perYear.isEmpty()) perYear.put(DEFAULT_YEAR, 0);

        // Program statistics for the chosen year, filtered by the search text.
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        Map<String, Integer> programs = new TreeMap<>();
        for (Enrollment e : enrollments) {
            if (!e.schoolYear().equals(year)) continue;
            String row = e.track() + " · " + e.electives();
            if (q.isEmpty() || row.toLowerCase(Locale.ROOT).contains(q)) programs.merge(row, 1, Integer::sum);
        }
        StringBuilder programRows = new StringBuilder();
        for (Map.Entry<String, Integer> p : programs.entrySet()) {
            programRows.append("<tr><td>").append(Html.esc(p.getKey())).append("</td><td class=\"num\">")
                    .append(p.getValue()).append("</td></tr>");
        }
        if (programs.isEmpty()) programRows.append("<tr><td colspan=\"2\">No enrollees match.</td></tr>");

        StringBuilder yearOptions = new StringBuilder();
        for (String y : perYear.keySet()) {
            yearOptions.append("<option").append(y.equals(year) ? " selected" : "").append(">")
                    .append(Html.esc(y)).append("</option>");
        }

        String body = """
            <h2 class="page-head">Dashboard</h2>
            <div class="dash">
              <div class="panel chart">
                %s
              </div>
              <div class="stat-grid">
                <div class="stat g students">%s<div class="num">%d</div><div class="lab">Students</div></div>
                <div class="stat n">%s<div class="num">%d</div><div class="lab">Pending</div></div>
                <div class="stat g">%s<div class="num">%d</div><div class="lab">Advisers assigned</div></div>
                <div class="stat n">%s<div class="num">0</div><div class="lab">Incomplete</div></div>
              </div>
              <div class="panel">
                <div class="head">Enrollees per track</div>
                <table><tr><th>Track · Electives</th><th class="num">%s</th></tr>%s</table>
              </div>
              <div class="panel">
                <div class="head">Program statistics</div>
                <form method="get" action="/admin" class="stat-form">
                  <label>School year</label>
                  <select name="sy">%s</select>
                  <label>Search track or electives</label>
                  <input name="q" type="search" value="%s" placeholder="for example ABM or Biology">
                  <button class="btn" type="submit">Search</button>
                </form>
                <table><tr><th>Track · Electives</th><th class="num">Enrolled</th></tr>%s</table>
              </div>
            </div>
            """.formatted(lineChart(perYear), ICON_PEOPLE, students, ICON_CLOCK, pending,
                ICON_TWO_PEOPLE, advisers, ICON_DOC, year, tableRowsOfYear(enrollments, year),
                yearOptions, Html.esc(query == null ? "" : query), programRows);
        return Layout.fullPage("Admin Dashboard", user, shell("dashboard", STYLE + body));
    }

    /** The adviser management page: type the name for each section. */
    /** Sections grouped by grade, the add-section form, and waitlist counts. */
    public static String advisers(User user, List<Section> sections, List<Enrollment> enrollments, String error) {
        long withAdviser = sections.stream().filter(Section::hasAdviser).count();
        long waitlisted = enrollments.stream().filter(e -> "WAITLISTED".equals(e.status())).count();
        String banner = error.isEmpty() ? "" : "<p class=\"error-box\">" + Html.esc(error) + "</p>";

        StringBuilder grades = new StringBuilder();
        for (int grade : new int[] {11, 12}) {
            StringBuilder cards = new StringBuilder();
            for (Section s : sections) {
                if (s.gradeLevel() == grade) cards.append(sectionCard(s));
            }
            grades.append("<h3 class=\"ad-grade\">Grade %d</h3><div class=\"ad-grid\">%s</div>".formatted(grade, cards));
        }

        String body = """
            <h2 class="page-head">Adviser Management</h2>
            %s
            <div class="ad-summary">
              <div class="ad-sum total"><b>%d</b><span>Sections</span></div>
              <div class="ad-sum ok"><b>%d</b><span>With an adviser</span></div>
              <div class="ad-sum warn"><b>%d</b><span>Need an adviser</span></div>
              <div class="ad-sum wait"><b>%d</b><span>Waitlisted students</span></div>
            </div>
            <div class="ad-panel">
              <div class="ad-ph">Sections by grade</div>
              <div class="ad-pb">
                %s
                %s
              </div>
            </div>
            """.formatted(banner, sections.size(), withAdviser, sections.size() - withAdviser, waitlisted,
                newSectionCard(), grades);
        return Layout.fullPage("Adviser Management", user, shell("advisers", STYLE + ADVISER_STYLE + body));
    }

    private static String sectionCard(Section s) {
        long waiting = EnrollmentDao.waitlistedFor(s.gradeLevel(), s.name());
        boolean full = s.enrolled() >= s.capacity();
        int bar = s.capacity() == 0 ? 0 : s.enrolled() * 100 / s.capacity();
        String right = full
                ? (waiting > 0 ? "Full &middot; " + waiting + " waitlisted" : "Full")
                : (s.capacity() - s.enrolled()) + " seats left";
        return """
            <div class="ad-card %s">
              <div class="ad-top"><div><div class="ad-title">%s</div><div class="ad-sub">Room %s</div></div>
                <span class="ad-chip %s">%s</span></div>
              <form method="post" action="/admin/assign" class="ad-field">
                <input type="hidden" name="id" value="%d">
                <input name="adviser" value="%s" placeholder="Type the adviser's name">
                <button class="ad-btn" type="submit">Save</button>
              </form>
              <div class="ad-bar"><i style="width:%d%%"></i></div>
              <div class="ad-meta"><span>%d / %d students</span><span class="%s">%s</span></div>
              <div class="ad-foot">%s</div>
            </div>
            """.formatted(s.hasAdviser() ? "done" : "needs", Html.esc(s.name()), Html.esc(s.room()),
                s.hasAdviser() ? "c-ok" : "c-warn", s.hasAdviser() ? "Assigned" : "Needs adviser",
                s.id(), Html.esc(s.adviser()), bar, s.enrolled(), s.capacity(),
                waiting > 0 ? "wl" : "", right, removeControl(s));
    }

    /** Remove is offered only for an empty section; a section with students shows why it cannot go. */
    private static String removeControl(Section s) {
        boolean seated = !EnrollmentDao.inSection(s.id()).isEmpty();
        if (seated) {
            return "<span class=\"ad-why\">Has students. Remove them from the section first.</span>"
                 + "<button class=\"ad-remove\" type=\"button\" disabled>Remove section</button>";
        }
        String adviser = s.hasAdviser() ? "Adviser: " + Html.esc(s.adviser()) : "No adviser";
        return "<span class=\"ad-why\">No students yet</span>"
             + "<button class=\"ad-remove\" type=\"button\" onclick=\"document.getElementById('rm-" + s.id() + "').showModal()\">Remove section</button>"
             + "<dialog class=\"rm-dlg\" id=\"rm-" + s.id() + "\" aria-labelledby=\"rm-title-" + s.id() + "\">"
             + "<h3 id=\"rm-title-" + s.id() + "\">Remove this section?</h3>"
             + "<div class=\"rm-what\"><b>" + Html.esc(s.name()) + " &middot; Room " + Html.esc(s.room()) + "</b>"
             + "Grade " + s.gradeLevel() + " &middot; No students &middot; " + adviser + "</div>"
             + "<p>This cannot be undone. The section will no longer appear in the adviser's list.</p>"
             + "<div class=\"rm-actions\">"
             + "<form method=\"dialog\"><button class=\"rm-cancel\" type=\"submit\">Cancel</button></form>"
             + "<form method=\"post\" action=\"/admin/sections/remove\">"
             + "<input type=\"hidden\" name=\"id\" value=\"" + s.id() + "\">"
             + "<button class=\"rm-remove\" type=\"submit\">Remove section</button></form>"
             + "</div></dialog>";
    }

    private static String newSectionCard() {
        StringBuilder options = new StringBuilder();
        EnrolleeForm.ELECTIVES_BY_TRACK.forEach((track, list) -> {
            options.append("<optgroup label=\"%s\">".formatted(track));
            for (String e : list) options.append("<option>%s</option>".formatted(Html.esc(e)));
            options.append("</optgroup>");
        });
        return """
            <div class="ad-card ad-new" id="new-section">
              <div class="ad-title">New section</div>
              <form method="post" action="/admin/sections" class="ad-form">
                <div class="ad-three">
                  <div><label>Grade</label><select name="grade"><option value="11">Grade 11</option><option value="12">Grade 12</option></select></div>
                  <div><label>Room</label><input name="room" placeholder="For example: 307"></div>
                  <div><label>Capacity</label><input name="capacity" type="number" min="1" max="100" value="40"></div>
                </div>
                <div><label>Electives (sets the track)</label><select name="electives">%s</select></div>
                <p class="ad-hint">Students waiting for these electives are seated first.</p>
                <button class="ad-btn" type="submit">Save section</button>
              </form>
            </div>
            """.formatted(options);
    }

    /** The admin's review screen: every form on the left, the picked one's answers and status on the right. */
    public static String enrollees(User user, List<Enrollment> enrollments, List<Section> sections, String error,
                                   java.util.Optional<Enrollment> selected) {
        StringBuilder forms = new StringBuilder();
        for (Enrollment e : enrollments) {
            boolean sel = selected.filter(x -> x.reference().equals(e.reference())).isPresent();
            forms.append("""
                <tr class="rv-row %s"><td>%s</td><td class="rv-name"><a href="/admin/enrollees?ref=%s">%s</a></td>
                <td><span class="rv-chip %s">%s</span></td></tr>
                """.formatted(sel ? "rv-sel" : "", Html.esc(e.lrn()), Html.esc(e.reference()),
                    Html.esc(e.fullName()), statusClass(e.status()), statusLabel(e.status())));
        }
        String detail = selected.map(e -> reviewDetail(e, sections))
                .orElse("<p class=\"rv-empty\">Choose a form on the left to review it.</p>");
        String body = STYLE + ENROLL_STYLE + REVIEW_STYLE + """
            <h1 class="page-head">Enrollees</h1>
            %s
            <div class="rv-cols">
              <div class="ap-panel rv-list"><h2>Enrollment forms</h2>
                <table>
                  <tr><th>LRN</th><th>Name</th><th>Status</th></tr>
                  %s
                </table>
              </div>
              <div class="ap-panel rv-detail"><h2>Review</h2>%s</div>
            </div>
            """.formatted(error.isEmpty() ? "" : "<p class=\"ap-err\">" + Html.esc(error) + "</p>",
                rowsOrNone(forms, 3, "No submitted forms yet."), detail);
        return Layout.fullPage("Enrollees", user, shell("enrollees", body));
    }

    private static String statusClass(String status) {
        return switch (status) {
            case "APPROVED" -> "rv-ok";
            case "WAITLISTED" -> "rv-hold";
            case "INCOMPLETE" -> "rv-bad";
            default -> "rv-wait";
        };
    }

    private static String statusLabel(String status) {
        return switch (status) {
            case "APPROVED" -> "Placed";
            case "WAITLISTED" -> "Waitlisted";
            case "INCOMPLETE" -> "Incomplete";
            default -> "Waiting";
        };
    }

    /** The answers, the registrar's requirement status and what the admin can do next for one form. */
    private static String reviewDetail(Enrollment e, List<Section> sections) {
        java.util.Set<String> received = EnrollmentDao.received(e.reference());
        StringBuilder reqs = new StringBuilder();
        for (String r : EnrollmentDao.REQUIREMENTS) {
            boolean ok = received.contains(r);
            reqs.append("<div class=\"rv-req\"><span>%s</span><span class=\"rv-chip %s\">%s</span></div>"
                    .formatted(Html.esc(r), ok ? "rv-ok" : "rv-bad", ok ? "Received" : "Missing"));
        }
        String where = sections.stream().filter(s -> s.id() == e.sectionId()).findFirst()
                .map(s -> s.name() + " &middot; Room " + s.room()).orElse("None yet");
        String status;
        String action = "";
        switch (e.status()) {
            case "APPROVED" -> {
                status = "<div class=\"rv-box ok\"><b>Placed in a section</b>Seat confirmed. The printed record shows this section.</div>";
                action = "<a class=\"ap-btn rv-print\" href=\"/admin/record?ref=" + Html.esc(e.reference()) + "\">Print record</a>";
            }
            case "WAITLISTED" -> {
                status = "<div class=\"rv-box hold\"><b>Waitlisted: no seat yet</b>" + Html.esc(e.grade()) + " " + Html.esc(e.electives())
                        + " is full. The student is placed in order when a section with a seat is added.</div>";
                action = "<button class=\"rv-btn-dis\" type=\"button\" disabled>Print record</button>"
                        + "<p class=\"rv-hint\">Print opens after the student has a seat.</p>";
            }
            case "INCOMPLETE" -> status = "<div class=\"rv-box bad\"><b>Returned by the registrar</b>" + Html.esc(EnrollmentDao.reason(e.reference())) + "</div>";
            default -> status = "<div class=\"rv-box\"><b>Waiting for the registrar</b>The registrar is checking the requirements.</div>";
        }
        return """
            <h3 class="rv-h">%s</h3>
            <dl class="rv-dl">
              <dt>LRN</dt><dd>%s</dd>
              <dt>Grade</dt><dd>%s</dd>
              <dt>Track</dt><dd>%s</dd>
              <dt>Electives</dt><dd>%s</dd>
              <dt>School year</dt><dd>%s</dd>
              <dt>Section</dt><dd>%s</dd>
            </dl>
            %s
            <h3 class="rv-h">Requirements (registrar)</h3>
            %s
            <div class="rv-actions">%s</div>
            """.formatted(Html.esc(e.fullName()), Html.esc(e.lrn()), Html.esc(e.grade()), Html.esc(e.track()),
                Html.esc(e.electives()), Html.esc(e.schoolYear()), where, status, reqs, action);
    }

    private static final String ADVISER_STYLE = """
        <style>
          .ad-summary { display: flex; gap: 12px; margin: 12px 0; }
          .ad-sum { flex: 1; padding: 10px 14px; }
          .ad-sum b { font-size: 22px; display: block; color: #01173d; }
          .ad-sum span { font-size: 12px; color: #374151; text-transform: uppercase; letter-spacing: .03em; }
          .ad-sum.total { background: #e4ebf6; }
          .ad-sum.ok { background: #e9f6ee; }
          .ad-sum.warn { background: #fff7d6; }
          .ad-sum.wait { background: #fbe9e7; }
          .ad-panel { background: #fff; box-shadow: 0 1px 3px rgba(0,0,0,.08); }
          .ad-ph { background: #dddddd; padding: 8px 14px; font-size: 13px; font-weight: 700; text-transform: uppercase; letter-spacing: .03em; }
          .ad-pb { padding: 12px 14px; display: flex; flex-direction: column; gap: 14px; }
          .ad-grade { font-size: 13px; font-weight: 700; color: #1e4e79; text-transform: uppercase; letter-spacing: .04em; border-bottom: 2px solid #1e4e79; padding-bottom: 3px; margin: 0 0 8px; }
          .ad-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
          .ad-card { padding: 10px 12px; display: flex; flex-direction: column; gap: 7px; background: #f5f7fa; }
          .ad-card.done { background: #e9f6ee; }
          .ad-card.needs { background: #fff7d6; }
          .ad-new { background: #e4ebf6; }
          .ad-top { display: flex; justify-content: space-between; align-items: flex-start; gap: 8px; }
          .ad-title { font-size: 15px; font-weight: 700; color: #01173d; }
          .ad-sub { font-size: 12px; color: #6b7280; }
          .ad-chip { font-size: 11px; font-weight: 700; text-transform: uppercase; letter-spacing: .03em; padding: 3px 8px; white-space: nowrap; }
          .c-ok { background: #dcf3e0; color: #1d5e2a; }
          .c-warn { background: #fff4d6; color: #7a5800; }
          .ad-field { display: flex; gap: 8px; margin: 0; }
          .ad-field input, .ad-form input, .ad-form select { flex: 1; min-width: 0; height: 32px; box-sizing: border-box; font: inherit; font-size: 13px; padding: 0 8px; border: 1px solid #c7ccd4; background: #fff; }
          .ad-form { display: flex; flex-direction: column; gap: 6px; margin: 0; }
          .ad-form label { display: block; font-size: 11px; font-weight: 700; color: #374151; text-transform: uppercase; letter-spacing: .03em; margin-bottom: 3px; }
          .ad-form select { width: 100%; }
          .ad-three { display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 8px; }
          .ad-three > div { min-width: 0; }
          .ad-three input, .ad-three select { width: 100%; }
          .ad-btn { background: #01173d; color: #fff; border: none; padding: 0 14px; height: 32px; font-weight: 700; font-size: 13px; cursor: pointer; }
          .ad-foot { margin-top: 12px; padding-top: 10px; display: flex; justify-content: space-between; align-items: center; gap: 10px; border-top: 1px solid #eceff3; }
          .ad-why { font-size: 12px; color: #6b7280; }
          .ad-foot form { margin: 0; }
          .ad-remove { background: #fff; color: #8a1f17; border: 1px solid #8a1f17; padding: 6px 12px; font-weight: 700; font-size: 13px; cursor: pointer; }
          .ad-remove:hover { background: #fde2e0; }
          .ad-remove:disabled { background: #f3f4f6; color: #9ca3af; border-color: #d1d5db; cursor: not-allowed; }
          .rm-dlg { border: none; border-radius: 8px; padding: 24px; max-width: 380px; box-shadow: 0 8px 24px rgba(0,0,0,.2); }
          .rm-dlg::backdrop { background: rgba(0,0,0,.35); }
          .rm-dlg h3 { margin: 0 0 8px; color: #111; font-size: 18px; }
          .rm-dlg p { margin: 0 0 8px; color: #374151; font-size: 14px; line-height: 1.5; }
          .rm-what { background: #f3f4f6; padding: 10px 12px; font-size: 14px; margin: 12px 0 18px; color: #374151; }
          .rm-what b { display: block; color: #111; }
          .rm-actions { display: flex; justify-content: flex-end; gap: 10px; }
          .rm-actions form { margin: 0; }
          .rm-cancel { background: #fff; color: #111; border: 1px solid #d1d5db; padding: 9px 16px; border-radius: 6px; font-weight: 600; cursor: pointer; font-size: 14px; }
          .rm-remove { background: #8a1f17; color: #fff; border: none; padding: 9px 16px; border-radius: 6px; font-weight: 700; cursor: pointer; font-size: 14px; }
          .rm-remove:hover { background: #6e1812; }
          .ad-hint { font-size: 11px; color: #01173d; font-weight: 700; margin: 0; }
          .ad-bar { height: 6px; background: #eceff3; }
          .ad-bar i { display: block; height: 100%; background: #1e4e79; }
          .ad-meta { font-size: 12px; color: #374151; display: flex; justify-content: space-between; }
          .wl { color: #8a1f17; font-weight: 700; }
        </style>
        """;

    private static final String REVIEW_STYLE = """
        <style>
          .rv-cols { display: flex; gap: 12px; margin-top: 12px; align-items: flex-start; }
          .rv-list { flex: 1.1; }
          .rv-detail { flex: 1; }
          .rv-sel td { background: #eef4ff; }
          .rv-row { cursor: pointer; }
          .rv-row:hover td { background: #eef4ff; }
          .rv-row:focus-within td { outline: 2px solid #1d4f8a; outline-offset: -2px; }
          .rv-name { position: relative; }
          .rv-name a { color: #222; font-weight: 400; text-decoration: none; }
          .rv-name a::after { content: ""; position: absolute; inset: 0; }
          .rv-name a:hover { text-decoration: underline; }
          .rv-name a:focus-visible { outline: none; }
          .rv-chip { display: inline-block; padding: 3px 8px; font-size: 12px; font-weight: 700; white-space: nowrap; }
          .rv-wait { background: #fff4d6; color: #7a5800; }
          .rv-ok { background: #dcf3e0; color: #1d5e2a; }
          .rv-bad { background: #fde2e0; color: #8a1f17; }
          .rv-hold { background: #e4ebf6; color: #01173d; }
          .rv-h { font-size: 13px; margin: 0 0 8px; text-transform: uppercase; letter-spacing: .03em; color: #374151; }
          .rv-dl { display: grid; grid-template-columns: 130px 1fr; gap: 6px 10px; font-size: 13px; margin: 0 0 14px; }
          .rv-dl dt { color: #6b7280; }
          .rv-dl dd { margin: 0; font-weight: 600; }
          .rv-req { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; border-bottom: 1px solid #eceff3; font-size: 13px; }
          .rv-actions { margin-top: 14px; }
          .rv-btn-dis { background: #cfd4dc; color: #6b7280; border: none; padding: 10px 16px; font-weight: 700; cursor: not-allowed; }
          .rv-hint { font-size: 12px; color: #4b5563; margin: 8px 0 0; }
          .rv-empty { color: #6b7280; }
          .rv-box { padding: 12px; margin: 0 0 14px; font-size: 13px; background: #f5f7fa; }
          .rv-box b { display: block; font-size: 14px; margin-bottom: 4px; }
          .rv-box.ok { background: #e9f6ee; color: #1d5e2a; }
          .rv-box.hold { background: #e4ebf6; color: #01173d; }
          .rv-box.bad { background: #fde2e0; color: #8a1f17; }
          .rv-print { display: inline-block; text-decoration: none; }
        </style>
        """;

    /** The printable approved record. The buttons and the sidebar are not printed. */
    public static String record(User user, Enrollment e, java.util.Optional<Section> section) {
        String room = section.map(s -> s.name().toUpperCase(java.util.Locale.ROOT) + " &middot; Room " + s.room())
                .orElse("Not placed");
        String adviser = section.filter(Section::hasAdviser).map(Section::adviser).orElse("To be assigned");
        Map<String, String> a = e.answers();
        String body = STYLE + ENROLL_STYLE + """
            <div class="rec-bar noprint">
              <button class="ap-btn" type="button" onclick="window.print()">Print record</button>
              <a href="/admin/enrollees">Back to enrollees</a>
            </div>
            <div class="sheet">
              <div class="sheet-head">
                <div>
                  <h2>Approved Student Record</h2>
                  <div class="sub">Dasmarinas East Integrated High School &middot; School year %s</div>
                </div>
                <div class="badge">APPROVED</div>
              </div>
              <div class="sec-title">Student</div>
              <div class="grid">
                <div><div class="k">Full name</div><div class="v">%s</div></div>
                <div><div class="k">LRN</div><div class="v">%s</div></div>
                <div><div class="k">Reference No.</div><div class="v">%s</div></div>
                <div><div class="k">Date of birth</div><div class="v">%s</div></div>
                <div><div class="k">Sex</div><div class="v">%s</div></div>
                <div><div class="k">Place of birth</div><div class="v">%s</div></div>
              </div>
              <div class="sec-title">Enrollment</div>
              <div class="grid">
                <div><div class="k">Grade level</div><div class="v">%s</div></div>
                <div><div class="k">Semester</div><div class="v">%s</div></div>
                <div><div class="k">Track</div><div class="v">%s</div></div>
                <div><div class="k">Electives</div><div class="v">%s</div></div>
                <div><div class="k">Section</div><div class="v">%s</div></div>
                <div><div class="k">Adviser</div><div class="v">%s</div></div>
              </div>
              <div class="foot"><div><div class="sig">Registrar's signature</div></div><div>Enrollment approved</div></div>
            </div>
            """.formatted(Html.esc(e.schoolYear()), Html.esc(e.fullName()), Html.esc(e.lrn()), Html.esc(e.reference()),
                Html.esc(a.getOrDefault("bday", "")), Html.esc(a.getOrDefault("sex", "")), Html.esc(a.getOrDefault("pob", "")),
                Html.esc(e.grade()), Html.esc(a.getOrDefault("sem", "")), Html.esc(e.track()), Html.esc(e.electives()),
                room, Html.esc(adviser));
        return Layout.fullPage("Approved Record", user, shell("enrollees", body));
    }

    private static String rowsOrNone(StringBuilder rows, int columns, String emptyText) {
        return rows.isEmpty() ? "<tr><td colspan=\"" + columns + "\">" + emptyText + "</td></tr>" : rows.toString();
    }

    private static final String ENROLL_STYLE = """
        <style>
          .ap-btn { display: inline-block; background: #1d4f8a; color: #fff; border: 0; padding: 8px 14px; font: inherit; font-size: 13px; font-weight: 700; cursor: pointer; text-decoration: none; }
          .ap-link { color: #1d4f8a; font-weight: 700; }
          .ap-panel { background: #fff; border: 1px solid #d5dad7; margin-bottom: 18px; }
          .ap-panel h2 { font-size: 13px; margin: 0; padding: 11px 16px; background: #e9ecea; text-transform: uppercase; letter-spacing: .04em; }
          .ap-panel table { width: 100%; border-collapse: collapse; font-size: 14px; }
          .ap-panel th, .ap-panel td { text-align: left; padding: 10px 14px; border-top: 1px solid #d5dad7; }
          .ap-panel th { color: #5f6b66; font-size: 12px; text-transform: uppercase; font-weight: 600; }
          .ap-err { color: #b23b3b; font-weight: 700; }
          .rec-bar { display: flex; gap: 14px; align-items: center; margin-bottom: 14px; }
          .rec-bar a { color: #1d4f8a; font-weight: 700; }
          .sheet { background: #fff; border: 1px solid #d5dad7; padding: 26px 30px; max-width: 820px; }
          .sheet-head { display: flex; justify-content: space-between; align-items: flex-start; border-bottom: 3px solid #0b1d3d; padding-bottom: 12px; }
          .sheet-head h2 { margin: 0; font-size: 20px; color: #0b1d3d; }
          .sheet-head .sub { color: #5f6b66; font-size: 13px; margin-top: 4px; }
          .badge { background: #1f8a46; color: #fff; padding: 6px 12px; font-weight: 700; font-size: 13px; }
          .sec-title { font-size: 12px; font-weight: 700; color: #fff; background: #0b1d3d; padding: 6px 10px; margin: 20px 0 10px; text-transform: uppercase; letter-spacing: .05em; }
          .grid { display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 14px 24px; }
          .k { font-size: 11px; color: #5f6b66; text-transform: uppercase; letter-spacing: .04em; }
          .v { font-size: 15px; font-weight: 700; margin-top: 2px; }
          .foot { margin-top: 26px; font-size: 12px; color: #5f6b66; display: flex; justify-content: space-between; }
          .sig { border-top: 1px solid #1d2421; width: 240px; padding-top: 4px; margin-top: 34px; }
          @media (max-width: 720px) { .grid { grid-template-columns: 1fr 1fr; } }
          @media print {
            @page { size: A4; margin: 12mm; }
            header.site, .admin-shell aside, .noprint { display: none !important; }
            .admin-shell { display: block; }
            .sheet { border: 0; padding: 0; max-width: none; }
          }
        </style>
        """;

    /** The sidebar with the admin links, and the page content beside it. */
    private static String shell(String active, String content) {
        return """
            <div class="admin-shell">
              <aside>
                <a href="/admin" class="%s">Dashboard</a>
                <a href="/admin/enrollees" class="%s">Enrollees</a>
                <a href="/admin/advisers" class="%s">Adviser Management</a>
                <a href="/admin/school-years" class="%s">School Years</a>
              </aside>
              <section class="admin-main">%s</section>
            </div>
            """.formatted(active.equals("dashboard") ? "on" : "", active.equals("enrollees") ? "on" : "",
                active.equals("advisers") ? "on" : "", active.equals("school-years") ? "on" : "", content);
    }

    /** Opens and closes school years, and moves the Grade 11 roster students to Grade 12 in the open year. */
    public static String schoolYears(User user, List<SchoolYearDao.SchoolYear> years,
                                     List<SchoolYearDao.Candidate> waiting, String done) {
        String open = years.stream().filter(y -> y.status().equals("OPEN")).map(SchoolYearDao.SchoolYear::year)
                .findFirst().orElse("");
        String flash = switch (done) {
            case "opened" -> "School year " + open + " is now open for enrollment.";
            case "closed" -> "The school year was closed. Its records are kept as they are.";
            case "moved" -> "Students were moved to Grade 12 for " + open + ".";
            default -> "";
        };
        String banner = flash.isEmpty() ? "" : "<div class=\"sy-flash\">" + Html.esc(flash) + "</div>";

        StringBuilder rows = new StringBuilder();
        int i = 0;
        for (SchoolYearDao.SchoolYear y : years) {
            boolean isOpen = y.status().equals("OPEN");
            rows.append("<tr class=\"sy-row\" style=\"animation-delay:").append(120 + i++ * 70).append("ms\"><td>")
                    .append(Html.esc(y.year())).append("</td><td>")
                    .append(isOpen ? "<span class=\"sy-live\"></span>Open for enrollment"
                                   : "<span class=\"sy-muted\">Closed</span>")
                    .append("</td><td class=\"sy-act\">");
            if (isOpen) {
                rows.append("<form method=\"post\" action=\"/admin/school-years/close\" onsubmit=\"return confirm('Are you sure you want to close the school year ")
                        .append(Html.esc(y.year())).append("? New enrollment for this year will stop. Its records are kept.')\">")
                        .append("<input type=\"hidden\" name=\"year\" value=\"").append(Html.esc(y.year())).append("\">")
                        .append("<button class=\"ad-btn sy-ghost\">Close year</button></form>");
            } else {
                String warn = open.isEmpty() ? "" : " The school year " + open + ", which is open now, will close.";
                rows.append("<form method=\"post\" action=\"/admin/school-years/open\" onsubmit=\"return confirm('Reopen the school year ")
                        .append(Html.esc(y.year())).append("? Enrollment for this year will start again.").append(warn).append("')\">")
                        .append("<input type=\"hidden\" name=\"year\" value=\"").append(Html.esc(y.year())).append("\">")
                        .append("<button class=\"ad-btn\">Reopen year</button></form>");
            }
            rows.append("</td></tr>");
        }

        String openWarn = open.isEmpty() ? "" : " The school year " + open + ", which is open now, will close.";
        String openForm = "<div class=\"sy-open-wrap\"><div class=\"sy-sub\">Open a new school year</div>"
                + "<form class=\"sy-open\" method=\"post\" action=\"/admin/school-years/open\" "
                + "onsubmit=\"return confirm('Open the school year for enrollment? Enrollment for it will start." + openWarn + "')\">"
                + "<label>School year<input name=\"year\" pattern=\"[0-9]{4}-[0-9]{4}\" required placeholder=\"2027-2028\"></label>"
                + "<button class=\"ad-btn\">Open for enrollment</button></form></div>";

        String moveBody;
        if (open.isEmpty()) {
            moveBody = "<p class=\"sy-note\">Open a school year first. Students move up only once a year is open.</p>";
        } else if (waiting.isEmpty()) {
            moveBody = "<p class=\"sy-note\">Everyone on the roster is already in " + Html.esc(open) + ".</p>";
        } else {
            String count = waiting.size() + " student(s)";
            StringBuilder t = new StringBuilder("<table class=\"sy-tbl\"><tr><th>Student</th><th>LRN</th><th>Now</th></tr>");
            int shown = Math.min(20, waiting.size());
            for (int j = 0; j < shown; j++) {
                SchoolYearDao.Candidate s = waiting.get(j);
                t.append("<tr class=\"sy-row\" style=\"animation-delay:").append(Math.min(j, 8) * 60).append("ms\"><td>")
                        .append(Html.esc(s.fullName())).append("</td><td>").append(Html.esc(s.lrn()))
                        .append("</td><td>Grade 11 · ").append(Html.esc(s.fromYear())).append("</td></tr>");
            }
            t.append("</table>");
            moveBody = "<p class=\"sy-count\"><b>" + waiting.size() + "</b> student(s) are waiting to move up to Grade 12.</p>"
                    + "<form method=\"post\" action=\"/admin/school-years/move\" onsubmit=\"return confirm('Move "
                    + count + " to Grade 12 for " + Html.esc(open) + "? Their Grade 11 enrollments stay as they are.')\">"
                    + "<button class=\"ad-btn sy-cta\">Move " + count + " to Grade 12</button></form>"
                    + "<p class=\"sy-note\">Each student's Grade 11 enrollment stays as it is.</p>"
                    + "<details class=\"sy-review\"><summary>Review the names (showing " + shown + " of " + waiting.size() + ")</summary>"
                    + t + "</details>";
        }
        String summary = "<div class=\"ad-summary\">"
                + "<div class=\"ad-sum ok\"><b>" + (open.isEmpty() ? "None" : Html.esc(open))
                + "</b><span>Open for enrollment</span></div>"
                + "<div class=\"ad-sum warn\"><b>" + waiting.size() + "</b><span>Waiting to move up</span></div></div>";

        String body = "<h2 class=\"page-head\">School Years</h2>" + banner + summary
                + "<div class=\"ad-panel sy-in\" style=\"animation-delay:0ms\"><div class=\"ad-ph\">School years</div>"
                + "<div class=\"ad-pb\"><table class=\"sy-tbl\"><tr><th>School year</th><th>Status</th><th></th></tr>"
                + rows + "</table>" + openForm + "</div></div>"
                + "<div class=\"ad-panel sy-in\" style=\"animation-delay:90ms\"><div class=\"ad-ph\">Move students to the next grade</div>"
                + "<div class=\"ad-pb\">" + moveBody + "</div></div>";
        return Layout.fullPage("School Years", user, STYLE + ADVISER_STYLE + SY_STYLE + shell("school-years", body));
    }

    private static final String SY_STYLE = """
        <style>
          .sy-tbl { width: 100%; border-collapse: collapse; font-size: 13px; }
          .sy-tbl th { text-align: left; color: #374151; font-size: 11px; text-transform: uppercase; letter-spacing: .03em; padding: 6px 8px; border-bottom: 1px solid #d5dad7; }
          .sy-tbl td { padding: 9px 8px; border-bottom: 1px solid #eceff3; }
          .sy-tbl tr:hover td { background: #f5f7fa; transition: background .15s ease-out; }
          .sy-act { text-align: right; }
          .sy-act form { margin: 0; display: inline-block; }
          .sy-muted { color: #6b7785; }
          .sy-live { display: inline-block; width: 8px; height: 8px; border-radius: 50%; background: #1f8a46; margin-right: 8px; vertical-align: middle; animation: sy-pulse 1.8s ease-in-out infinite; }
          .sy-ghost { background: #fff; color: #01173d; border: 1px solid #c7ccd4; }
          .sy-cta { background: #1f8a46; }
          .sy-open-wrap { margin-top: 16px; padding-top: 14px; border-top: 1px solid #d5dad7; }
          .sy-sub { font-size: 11px; font-weight: 700; text-transform: uppercase; letter-spacing: .03em; color: #374151; margin-bottom: 8px; }
          .sy-open { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; margin: 0; }
          .sy-open label { display: flex; align-items: center; gap: 8px; font-size: 13px; color: #374151; }
          .sy-open input { width: 170px; height: 32px; box-sizing: border-box; font: inherit; font-size: 13px; padding: 0 8px; border: 1px solid #c7ccd4; }
          .sy-open .ad-btn { height: 32px; margin: 0; }
          .sy-note { font-size: 13px; color: #374151; margin: 0; }
          .sy-count { font-size: 14px; color: #1a2433; margin: 0 0 12px; }
          .sy-count b { color: #01173d; font-size: 20px; }
          .sy-review { margin-top: 14px; font-size: 13px; }
          .sy-review summary { cursor: pointer; color: #01173d; font-weight: 700; padding: 6px 0; }
          .sy-flash { background: #e9f6ee; border-left: 0; padding: 10px 14px; font-size: 13px; margin: 0 0 12px; animation: sy-slide .4s ease-out both; }
          .ad-btn { transition: transform .15s ease-out, background .15s ease-out; }
          .ad-btn:not(:disabled):active { transform: scale(.96); }
          .sy-in { animation: sy-rise .45s ease-out both; }
          .sy-row { animation: sy-rise .35s ease-out both; }
          @keyframes sy-rise { from { opacity: 0; transform: translateY(12px); } to { opacity: 1; transform: none; } }
          @keyframes sy-slide { from { opacity: 0; transform: translateX(-10px); } to { opacity: 1; transform: none; } }
          @keyframes sy-pulse { 0%, 100% { box-shadow: 0 0 0 0 rgba(31, 138, 70, .5); } 70% { box-shadow: 0 0 0 7px rgba(31, 138, 70, 0); } }
          @media (prefers-reduced-motion: reduce) {
            .sy-in, .sy-row, .sy-live, .sy-flash { animation: none; }
            .ad-btn { transition: none; }
          }
        </style>
        """;

    private static String tableRowsOfYear(List<Enrollment> enrollments, String year) {
        Map<String, Integer> counts = new TreeMap<>();
        for (Enrollment e : enrollments) {
            if (e.schoolYear().equals(year)) counts.merge(e.track() + " · " + e.electives(), 1, Integer::sum);
        }
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Integer> c : counts.entrySet()) {
            out.append("<tr><td>").append(Html.esc(c.getKey())).append("</td><td class=\"num\">")
                    .append(c.getValue()).append("</td></tr>");
        }
        return out.isEmpty() ? "<tr><td colspan=\"2\">No enrollees yet.</td></tr>" : out.toString();
    }

    /** A line graph of enrollees per school year, with horizontal gridlines and value labels on the left. */
    private static String lineChart(Map<String, Integer> perYear) {
        int max = Math.max(1, perYear.values().stream().mapToInt(Integer::intValue).max().orElse(1));
        int top = ((max + 3) / 4) * 4; // the scale tops out at a multiple of 4
        int n = perYear.size();
        StringBuilder grid = new StringBuilder();
        StringBuilder ticks = new StringBuilder();
        for (int k = 1; k <= 4; k++) {
            int v = top * k / 4;
            int y = 200 - (int) Math.round(v * 160.0 / top);
            grid.append("<line x1=\"40\" y1=\"").append(y).append("\" x2=\"390\" y2=\"").append(y)
                    .append("\" stroke=\"#9a9a9a\"/>");
        }
        for (int k = 0; k <= 4; k++) {
            int v = top * k / 4;
            int y = 200 - (int) Math.round(v * 160.0 / top);
            ticks.append("<text x=\"34\" y=\"").append(y + 4).append("\" text-anchor=\"end\">").append(v).append("</text>");
        }
        StringBuilder points = new StringBuilder();
        StringBuilder dots = new StringBuilder();
        StringBuilder labels = new StringBuilder();
        int i = 0;
        for (Map.Entry<String, Integer> e : perYear.entrySet()) {
            int x = n == 1 ? 200 : 60 + i * (320 / (n - 1));
            int y = 200 - (int) Math.round(e.getValue() * 160.0 / top);
            points.append(x).append(',').append(y).append(' ');
            dots.append("<circle cx=\"").append(x).append("\" cy=\"").append(y).append("\" r=\"5\"/>");
            labels.append("<text x=\"").append(x).append("\" y=\"222\" text-anchor=\"middle\">")
                    .append(Html.esc(e.getKey())).append("</text>");
            labels.append("<text x=\"").append(x).append("\" y=\"").append(y - 10)
                    .append("\" text-anchor=\"middle\" font-weight=\"700\">").append(e.getValue()).append("</text>");
            i++;
        }
        return "<svg viewBox=\"0 0 400 240\" role=\"img\" aria-label=\"Enrollees per school year\">"
                + grid
                + "<line x1=\"40\" y1=\"200\" x2=\"390\" y2=\"200\" stroke=\"#555\"/>"
                + "<line x1=\"40\" y1=\"20\" x2=\"40\" y2=\"200\" stroke=\"#555\"/>"
                + "<polyline points=\"" + points + "\" fill=\"none\" stroke=\"#111111\" stroke-width=\"3\"/>"
                + "<g fill=\"#111111\">" + dots + "</g>"
                + "<g font-size=\"11\" fill=\"#444\">" + ticks + "</g>"
                + "<g font-size=\"12\" fill=\"#222\">" + labels + "</g></svg>";
    }

    private static final String ICON_PEOPLE = "<svg viewBox=\"0 0 24 24\" fill=\"#fff\" aria-hidden=\"true\"><circle cx=\"12\" cy=\"8\" r=\"4.2\"/><path d=\"M3.5 22c0-4.8 3.8-8 8.5-8s8.5 3.2 8.5 8z\"/></svg>";
    private static final String ICON_CLOCK = "<svg viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"#fff\" stroke-width=\"1.6\" aria-hidden=\"true\"><path d=\"M13 3H6v18h12V9z\"/><path d=\"M13 3v6h6\"/><circle cx=\"16\" cy=\"16\" r=\"4.5\"/><path d=\"M16 13.8V16l1.6 1\" stroke-linecap=\"round\"/></svg>";
    private static final String ICON_TWO_PEOPLE = "<svg viewBox=\"1.5 4.5 19.5 17\" fill=\"#fff\" aria-hidden=\"true\"><circle cx=\"8\" cy=\"8\" r=\"3.4\"/><path d=\"M1.5 20c0-3.6 2.8-6 6.5-6s6.5 2.4 6.5 6z\"/><circle cx=\"16.5\" cy=\"9\" r=\"3\"/><path d=\"M12 21c0-3.2 2-5.4 4.5-5.4S21 17.8 21 21z\"/></svg>";
    private static final String ICON_DOC = "<svg viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"#fff\" stroke-width=\"1.6\" aria-hidden=\"true\"><path d=\"M6 2h8l5 5v15H6z\"/><path d=\"M14 2v5h5\"/><path d=\"M12 10v5\" stroke-linecap=\"round\"/><circle cx=\"12\" cy=\"18\" r=\"1\" fill=\"#fff\"/></svg>";

    private static final String STYLE = """
        <style>
          .admin-shell { display: grid; grid-template-columns: 200px 1fr; min-height: calc(100vh - 92px); margin-top: 0; background: #fff; }
          .admin-shell aside { background: #01173d; color: #fff; padding: 14px 0; }
          .admin-shell aside a { display: block; padding: 10px 18px; color: #dbe4f3; text-decoration: none; }
          .admin-shell aside a.on { background: #1f4e79; color: #fff; font-weight: 700; border-left: 4px solid #6ee7b7; padding-left: 14px; }
          .admin-main { padding: 14px; }
          .dash { display: grid; grid-template-columns: 1fr 1.45fr; gap: 8px; }
          .panel { background: #d4d4d4; padding: 12px; }
          .panel .head { background: #c9c9c9; padding: 10px 12px; font-weight: 700; text-transform: uppercase; font-size: 13px; margin: -12px -12px 10px; }
          .chart svg { width: 100%; height: auto; display: block; background: #d4d4d4; }
          .stat-grid { grid-column: 2; display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
          .stat { position: relative; overflow: hidden; color: #fff; padding: 8px 14px; min-height: 84px; display: flex; flex-direction: column; justify-content: space-between; align-items: flex-end; text-align: right; }
          .stat.g { background: #13610f; }
          .stat.n { background: #0b1d3d; }
          .stat svg { position: absolute; left: 4px; top: 50%; transform: translateY(-50%); height: calc(100% - 8px); width: auto; aspect-ratio: 1; opacity: .18; }
          .stat.n svg, .stat.students svg { left: -4px; }
          .stat .num { font-family: "Bebas Neue", Impact, "Arial Narrow", sans-serif; font-size: 58px; line-height: .9; }
          .stat .lab { font-size: 15px; }
          .dash table { width: 100%; border-collapse: collapse; font-size: 13px; background: #dcdcdc; }
          .dash th, .dash td { text-align: left; padding: 5px 6px; border-bottom: 1px solid #bdbdbd; }
          .num { text-align: right; font-weight: 700; }
          .dash input, .dash select { width: 100%; padding: 6px; margin: 4px 0 8px; }
          .dash label { font-size: 12px; font-weight: 700; }
          .admin-main table { width: 100%; border-collapse: collapse; margin-top: 12px; }
          .admin-main th, .admin-main td { text-align: left; padding: 8px; border-bottom: 1px solid #e3e7ec; }
          .admin-main form { display: flex; gap: 8px; margin: 0; }
          .admin-main input { flex: 1; padding: 6px; }
          main.wide { padding: 0 !important; }
          .page-head { background: #dddddd; color: #222; padding: 10px 14px; margin: 0 0 10px; font-size: 13px; font-weight: 700; text-transform: uppercase; letter-spacing: .02em; }
          .admin-main { padding-top: 0; }
          .admin-main h1 { margin: 0 0 8px; }
          .stat-form { flex-wrap: wrap; align-items: flex-end; gap: 4px 8px; }
          .stat-form label { flex: 0 0 100%; }
          .stat-form select, .stat-form input { width: auto; flex: 1 1 160px; min-width: 0; margin: 0; }
          .error-box { background: #fdecea; color: #b42318; border: 1px solid #b42318; padding: 10px; font-weight: 700; }
          @media (max-width: 720px) {
            .admin-shell, .dash { grid-template-columns: 1fr; }
            .stat-grid { grid-column: auto; }
          }
        </style>
        """;
}
