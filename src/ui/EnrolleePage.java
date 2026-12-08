package ui;

import model.EnrolleeForm;
import model.EnrolleeForm.Field;
import model.EnrolleeForm.FormSection;
import model.EnrolleeForm.Kind;
import model.User;
import util.Html;
import model.EastianHelp;

import java.util.List;
import java.util.Map;

/**
 * The enrollee pages: the form, the error list, and the printable copy after submitting.
 * Questions and checks live in model/EnrolleeForm.java. The look lives in the STYLE block below.
 */
public final class EnrolleePage {
    private EnrolleePage() {}

    private static final String STYLE = """
        <style>
          .enroll section { border: 1px solid #d5dad7; border-radius: 8px; padding: 16px; margin: 16px 0; }
          .enroll h2 { font-size: 16px; margin: 0 0 12px; color: #01173d; }
          .enroll .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 12px 16px; }
          .enroll .full { grid-column: 1 / -1; }
          .enroll .fld label { margin-top: 0; font-size: 13px; }
          .enroll .fld input, .enroll .fld select { height: 40px; margin-top: 4px; }
          .enroll .fld select { width: 100%; padding: 0 8px; font-size: 15px; box-sizing: border-box; }
          .enroll .qlabel { display: block; font-size: 13px; font-weight: bold; margin-bottom: 4px; }
          .enroll .checks { display: flex; flex-wrap: wrap; gap: 8px 16px; align-items: center; }
          .enroll .checks label, .enroll label.check { display: inline-flex; gap: 6px; align-items: center; font-weight: normal; margin: 0; }
          .enroll .checks input, .enroll label.check input { width: 18px; height: 18px; margin: 0; }
          .enroll .hint { font-size: 12px; color: #5f6b66; margin-top: 4px; }
          .enroll .note { font-size: 14px; line-height: 1.5; margin: 0 0 12px; }
          .enroll .actions { display: flex; justify-content: space-between; gap: 12px; margin-top: 12px; flex-wrap: wrap; }
          .enroll .actions button { margin-top: 0; }
          .enroll .ghost { background: #fff; color: #01173d; border: 1px solid #01173d; }
          .enroll dialog { width: min(820px, 94vw); max-height: 88vh; border: none; border-radius: 12px; padding: 0; }
          .enroll dialog .head { padding: 18px 22px; border-bottom: 1px solid #d5dad7; }
          .enroll dialog .body { padding: 6px 22px; overflow: auto; max-height: 60vh; font-size: 14px; }
          .enroll dialog .foot { display: flex; justify-content: flex-end; gap: 12px; padding: 14px 22px; border-top: 1px solid #d5dad7; }
          .enroll table.answers { width: 100%; border-collapse: collapse; font-size: 14px; }
          .enroll table.answers td { padding: 6px 8px 6px 0; border-bottom: 1px solid #eee; vertical-align: top; }
          .enroll table.answers td.k { width: 42%; color: #5f6b66; }
          .enroll table.answers td.v { font-weight: bold; }
          .enroll .ref { font-size: 28px; font-weight: bold; color: #01173d; margin: 8px 0 16px; }
          .eastian { position: fixed; right: 16px; bottom: 88px; width: 300px; max-width: calc(100vw - 32px); max-height: 70vh; overflow: auto; z-index: 50; border: 1px solid #d5dad7; border-radius: 12px; background: #fbfcfd; box-shadow: 0 8px 24px rgba(1, 23, 61, .18); }
          .ea-fab { position: fixed; right: 16px; bottom: 16px; z-index: 51; width: 56px; height: 56px; padding: 0; border: 2px solid #f2b84b; border-radius: 50%; background: #01173d; box-shadow: 0 4px 12px rgba(1, 23, 61, .3); cursor: pointer; display: flex; align-items: center; justify-content: center; }
          .ea-fab svg { width: 40px; height: 40px; display: block; }
          .ea-wave { transform-origin: 50% 90%; animation: ea-wave .7s ease-in-out; }
          .ea-pop { animation: ea-pop .25s ease-out; }
          @keyframes ea-wave { 0% { transform: rotate(0); } 20% { transform: rotate(-12deg); } 40% { transform: rotate(10deg); } 60% { transform: rotate(-6deg); } 80% { transform: rotate(3deg); } 100% { transform: rotate(0); } }
          @keyframes ea-pop { from { opacity: .4; transform: scale(.96); } to { opacity: 1; transform: none; } }
          @media (prefers-reduced-motion: reduce) { .ea-wave, .ea-pop { animation: none; } }
          .ea-fab:focus-visible, .eastian .ea-close:focus-visible { outline: 3px solid #1d4f8a; outline-offset: 3px; }
          .ea-tip { position: fixed; right: 16px; bottom: 88px; z-index: 52; width: 250px; max-width: calc(100vw - 32px); box-sizing: border-box; background: #fff; border: 1px solid #d5dad7; border-radius: 12px; box-shadow: 0 6px 18px rgba(0, 0, 0, .12); padding: 12px 14px; font-size: 14px; }
          .ea-tip::after { content: ""; position: absolute; right: 26px; bottom: -8px; width: 14px; height: 14px; background: #fff; border-right: 1px solid #d5dad7; border-bottom: 1px solid #d5dad7; transform: rotate(45deg); }
          .ea-tip .row { display: flex; align-items: flex-start; gap: 8px; }
          .ea-tip b { color: #01173d; }
          .ea-tip p { margin: 4px 0 0; color: #5f6b66; font-size: 13px; line-height: 1.4; }
          .ea-tip .ea-tip-x { margin-left: auto; background: none; border: none; font-size: 20px; line-height: 1; color: #5f6b66; cursor: pointer; }
          .ea-tip .ea-gotit { margin-top: 10px; font: inherit; font-size: 13px; font-weight: bold; color: #1d4f8a; background: #fff; border: 1px solid #1d4f8a; border-radius: 999px; padding: 4px 12px; cursor: pointer; }
          .eastian .ea-close { margin-left: auto; background: none; border: none; font-size: 22px; line-height: 1; color: #5f6b66; cursor: pointer; padding: 0 2px; }
          .eastian .head { display: flex; align-items: center; gap: 10px; padding: 12px 14px; background: #eef2f8; border-bottom: 1px solid #d5dad7; }
          .eastian .head svg { width: 34px; height: 34px; flex: none; }
          .eastian .name { font-weight: bold; color: #01173d; }
          .eastian .sub { font-size: 12px; color: #5f6b66; }
          .eastian .body { padding: 14px; font-size: 14px; line-height: 1.5; }
          .eastian .bubble { background: #fff; border: 1px solid #d5dad7; border-radius: 10px 10px 10px 2px; padding: 10px 12px; }
          .eastian .bubble b { color: #01173d; }
          .eastian .ex { border: 1px dashed #1d4f8a; background: #f5f9ff; border-radius: 8px; padding: 10px 12px; margin-top: 10px; }
          .eastian .ex .tag { font-size: 11px; font-weight: bold; color: #1d4f8a; text-transform: uppercase; letter-spacing: .4px; }
          .eastian .ex .val { font-weight: bold; color: #111827; margin-top: 4px; }
          .eastian .ex .why { font-size: 12px; color: #5f6b66; margin-top: 4px; }
          .eastian .chip { margin-top: 10px; font: inherit; font-size: 12px; font-weight: bold; color: #1d4f8a; background: #fff; border: 1px solid #1d4f8a; border-radius: 999px; padding: 4px 12px; cursor: pointer; }
          .eastian .foot { font-size: 12px; color: #5f6b66; padding: 10px 14px; border-top: 1px solid #d5dad7; }
          @media print {
            header, .noprint, .actions, dialog, .eastian, .ea-fab { display: none !important; }
            main { box-shadow: none; margin: 0; }
            section { break-inside: avoid; }
          }
        </style>
        """;

    private static final String LOGO_SVG = """
        <svg viewBox="0 0 200 200" aria-hidden="true"><rect width="200" height="200" rx="36" fill="#01173d"/><path d="M50 124 A50 50 0 0 1 150 124 Z" fill="#f2b84b"/><rect x="34" y="132" width="132" height="14" rx="7" fill="#f2b84b"/></svg>""";

    private static final String EASTIAN_PANEL = """
        <button id="ea-open" class="ea-fab noprint" type="button" aria-expanded="false" aria-controls="ea-panel" aria-label="Ask Eastian for help">
          """ + LOGO_SVG + """
        </button>
        <div id="ea-tip" class="ea-tip noprint" role="note" hidden>
          <div class="row">
            <div><b>Need help with a question?</b>
              <p>Tap Eastian in the corner to see what it means.</p></div>
            <button id="ea-tip-x" class="ea-tip-x" type="button" aria-label="Close tip">&times;</button>
          </div>
          <button id="ea-gotit" class="ea-gotit" type="button">Got it</button>
        </div>
        <aside id="ea-panel" class="eastian noprint" aria-label="Eastian help" hidden>
          <div class="head">
            """ + LOGO_SVG + """
            <div><div class="name">Eastian</div><div class="sub">Enrollment help assistant</div></div>
            <button id="ea-close" class="ea-close" type="button" aria-label="Close Eastian">&times;</button>
          </div>
          <div class="body">
            <div class="bubble" id="ea-text" aria-live="polite">Tap a question to see what it means.</div>
            <div class="ex" id="ea-ex" hidden><div class="tag">Example</div><div class="val" id="ea-exval"></div>
              <div class="why">A sample only. Write your own answer. Eastian does not fill it in for you.</div></div>
            <button type="button" class="chip" id="ea-show" hidden>Show an example</button>
          </div>
          <div class="foot">Eastian explains each question. It does not fill in answers for you.</div>
        </aside>
        """;

    private static final String EASTIAN_SCRIPT = """
        <script>
        (function () {
          var form = document.getElementById('enrolleeForm');
          var text = document.getElementById('ea-text');
          var exBox = document.getElementById('ea-ex');
          var exVal = document.getElementById('ea-exval');
          var showBtn = document.getElementById('ea-show');
          if (!form || !text) return;
          var lastExample = '';

          function helpFor(name) {
            return EASTIAN.fields[name] || EASTIAN.fields[name.replace(/[0-9]+$/, '')] || null;
          }
          function titleFor(el) {
            var fld = el.closest('.fld');
            if (fld && fld.querySelector('label')) return fld.querySelector('label').textContent.trim();
            var sec = el.closest('section');
            return sec && sec.querySelector('h2') ? sec.querySelector('h2').textContent.trim() : el.name;
          }
          var lastTitle = '';
          function show(title, h) {
            if (title !== lastTitle) {
              lastTitle = title;
              text.classList.remove('ea-pop');
              void text.offsetWidth;
              text.classList.add('ea-pop');
              document.querySelectorAll('.ea-fab svg, .eastian .head svg').forEach(function (svg) {
                svg.classList.remove('ea-wave');
                void svg.getBoundingClientRect();
                svg.classList.add('ea-wave');
              });
            }
            text.textContent = '';
            var b = document.createElement('b'); b.textContent = title;
            text.appendChild(b);
            text.appendChild(document.createElement('br'));
            text.appendChild(document.createTextNode(h ? h.e : 'No explanation for this question yet.'));
            lastExample = h && h.x ? h.x : '';
            exBox.hidden = true;
            showBtn.hidden = !lastExample;
            showBtn.textContent = 'Show an example';
          }
          function showOption(label) {
            var h = EASTIAN.options[label];
            if (h) show(label, h);
          }

          form.addEventListener('focusin', function (e) {
            var el = e.target;
            if (!el.name) return;
            if ((el.name === 'track' || el.name === 'electives') && el.value && EASTIAN.options[el.value]) {
              showOption(el.value);
              return;
            }
            show(titleFor(el), helpFor(el.name));
          });
          form.addEventListener('change', function (e) {
            var el = e.target;
            if (el.name === 'track' || el.name === 'electives') {
              if (el.value && EASTIAN.options[el.value]) showOption(el.value);
            }
          });
          var fab = document.getElementById('ea-open');
          var panel = document.getElementById('ea-panel');
          var closeBtn = document.getElementById('ea-close');
          var tip = document.getElementById('ea-tip');
          function tipSeen() { try { return localStorage.getItem('eastianTipSeen') === '1'; } catch (e) { return false; } }
          function dismissTip() {
            tip.hidden = true;
            try { localStorage.setItem('eastianTipSeen', '1'); } catch (e) { /* private window: the tip may show again */ }
          }
          if (!tipSeen()) tip.hidden = false;
          document.getElementById('ea-tip-x').addEventListener('click', dismissTip);
          document.getElementById('ea-gotit').addEventListener('click', dismissTip);

          function setOpen(open) {
            panel.hidden = !open;
            fab.setAttribute('aria-expanded', String(open));
            if (open) { dismissTip(); closeBtn.focus(); }
          }
          function closePanel() { setOpen(false); fab.focus(); }
          fab.addEventListener('click', function () { setOpen(panel.hidden); });
          closeBtn.addEventListener('click', closePanel);
          document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && !panel.hidden) closePanel();
          });
          showBtn.addEventListener('click', function () {
            if (exBox.hidden) {
              exVal.textContent = lastExample;
              exBox.hidden = false;
              showBtn.textContent = 'Hide example';
            } else {
              exBox.hidden = true;
              showBtn.textContent = 'Show an example';
            }
          });
        })();
        </script>
        """;

    /** Fills the LRN when the last name, first name and birthdate match one student on the roster. */
    private static final String ROSTER_SCRIPT = """
        <script>
        (function () {
          var last = document.getElementById('last'), first = document.getElementById('first');
          var bday = document.getElementById('bday'), lrn = document.getElementById('lrn');
          if (!last || !first || !bday || !lrn) return;
          var note = document.createElement('div');
          note.className = 'hint';
          note.style.color = '#1f8a46';
          note.style.display = 'none';
          note.textContent = '\\u2713 Found in the school roster. LRN was filled in from your name and birthdate.';
          lrn.parentElement.appendChild(note);
          var latest = 0;
          function lookup() {
            if (!last.value.trim() || !first.value.trim() || !bday.value) return;
            var mine = ++latest;
            fetch('/enrollee/lookup?last=' + encodeURIComponent(last.value) + '&first=' + encodeURIComponent(first.value)
                  + '&bday=' + encodeURIComponent(bday.value))
              .then(function (r) { return r.json(); })
              .then(function (d) {
                if (mine !== latest) return;
                if (!d.lrn) { note.style.display = 'none'; return; }
                lrn.value = d.lrn;
                lrn.style.background = '#eef8f1';
                lrn.style.borderColor = '#1f8a46';
                note.style.display = 'block';
              })
              .catch(function () {});
          }
          [last, first, bday].forEach(function (f) { f.addEventListener('input', lookup); });
          bday.addEventListener('change', lookup);
        })();
        </script>
        """;

    /** The enrollee form, with the review screen and the browser checks for each question. */
    public static String render(User user) {
        StringBuilder sections = new StringBuilder();
        for (FormSection s : EnrolleeForm.sections()) {
            sections.append(sectionHtml(s));
        }
        String body = STYLE + """
            <div class="enroll">
            <h1>Basic Education Enrollment Form</h1>
            <p>Complete all fields. Type in CAPITAL letters only. Choose from the lists where shown.</p>
            <div class="hint">After you submit, you get a reference number and a printable copy.</div>
            <div class="ew">
            <div>
            <form id="enrolleeForm" method="post" action="/enrollee/submit">
            """ + sections + """
              <div class="actions">
                <button class="btn ghost" type="button" onclick="history.back()">Back</button>
                <button id="reviewBtn" class="btn" type="button">Review and submit</button>
              </div>
            </form>
            </div>
            """ + EASTIAN_PANEL + """
            </div>
            <dialog id="review">
              <div class="head">
                <h2 style="margin:0;font-size:20px">Review your answers</h2>
                <p style="margin:6px 0 0;font-size:14px;color:#5f6b66">Check every spelling and number. After you submit, only the registrar can change them.</p>
              </div>
              <div id="reviewBody" class="body"></div>
              <div id="reviewCount" style="padding:10px 22px;font-size:13px;color:#5f6b66;border-top:1px solid #eee"></div>
              <div class="foot">
                <button id="editBtn" class="btn ghost" type="button">Edit answers</button>
                <button id="confirmBtn" class="btn" type="button">Confirm and submit</button>
              </div>
            </dialog>
            </div>
            """ + "<script>const ELECTIVES = " + EnrolleeForm.electivesJson() + ";</script>" + SCRIPT
            + "<script>const EASTIAN = " + EastianHelp.json() + ";</script>" + EASTIAN_SCRIPT + ROSTER_SCRIPT + LIVE_SCRIPT;
        return Layout.appPage("Enrollment Form", user, body);
    }

    /** The page shown when the answers have problems. */
    public static String errors(User user, List<String> errors) {
        StringBuilder items = new StringBuilder();
        for (String e : errors) items.append("<li>").append(Html.esc(e)).append("</li>");
        String body = """
            <h1>Please fix these answers</h1>
            <ul>%s</ul>
            <p>Go back to the form, fix the answers, and submit again.</p>
            <button class="btn" type="button" onclick="history.back()">Go back and fix</button>
            """.formatted(items);
        return Layout.appPage("Check your form", user, body);
    }

    /** The printable copy shown after a successful submit. */
    /** The page shown after a successful submit: the printable copy in the paper layout. */
    public static String confirmation(User user, String reference, Map<String, String> answers) {
        String body = STYLE + """
            <div class="enroll noprint">
            <div class="actions">
              <button class="btn" type="button" onclick="window.print()">Print this copy</button>
              <a href="/enrollee">Start a new form</a>
            </div>
            </div>
            """ + PrintedCopy.render(reference, answers);
        return Layout.appPage("Enrollment Submitted", user, body);
    }

    private static String sectionHtml(FormSection s) {
        StringBuilder html = new StringBuilder();
        html.append("<section><h2>").append(Html.esc(s.title())).append("</h2>");
        if (!s.note().isEmpty()) html.append("<p class=\"note\">").append(Html.esc(s.note())).append("</p>");
        html.append("<div class=\"grid\">");
        for (Field f : s.fields()) html.append(fieldHtml(f));
        html.append("</div></section>");
        return html.toString();
    }

    private static String fieldHtml(Field f) {
        String width = f.fullWidth() ? " full" : "";
        String required = f.required() ? " required" : "";
        String name = Html.esc(f.name());
        StringBuilder html = new StringBuilder();
        switch (f.kind()) {
            case TEXT -> {
                String mode = f.rule().equals("digits") ? " inputmode=\"numeric\"" : "";
                String max = f.length() > 0 ? " maxlength=\"" + f.length() + "\"" : "";
                html.append("<div class=\"fld").append(width).append("\">")
                        .append("<label for=\"").append(name).append("\">").append(Html.esc(f.label())).append("</label>")
                        .append("<input id=\"").append(name).append("\" name=\"").append(name)
                        .append("\" data-rule=\"").append(f.rule()).append("\" autocomplete=\"off\" spellcheck=\"false\"")
                        .append(mode).append(max).append(required).append(">")
                        .append(hintHtml(f)).append("</div>");
            }
            case DATE -> html.append("<div class=\"fld").append(width).append("\">")
                    .append("<label for=\"").append(name).append("\">").append(Html.esc(f.label())).append("</label>")
                    .append("<input type=\"date\" id=\"").append(name).append("\" name=\"").append(name)
                    .append("\"").append(required).append("></div>");
            case SELECT -> {
                html.append("<div class=\"fld").append(width).append("\">")
                        .append("<label for=\"").append(name).append("\">").append(Html.esc(f.label())).append("</label>")
                        .append("<select id=\"").append(name).append("\" name=\"").append(name).append("\"")
                        .append(required).append(name.equals("electives") ? " disabled" : "").append("><option value=\"\">Select</option>");
                for (String o : name.equals("electives") ? f.options().subList(0, 0) : f.options()) {
                    html.append("<option>").append(Html.esc(o)).append("</option>");
                }
                html.append("</select></div>");
            }
            case RADIO -> {
                html.append("<div class=\"qwrap").append(width).append("\">")
                        .append("<span class=\"qlabel\">").append(Html.esc(f.label())).append("</span><div class=\"checks\">");
                boolean first = true;
                for (String o : f.options()) {
                    html.append("<label><input type=\"radio\" name=\"").append(name).append("\" value=\"")
                            .append(Html.esc(o)).append("\"").append(first ? required : "").append("> ")
                            .append(Html.esc(o)).append("</label>");
                    first = false;
                }
                html.append("</div></div>");
            }
            case CHECK -> html.append("<div class=\"fld").append(width).append("\">")
                    .append("<label class=\"check\"><input type=\"checkbox\" id=\"").append(name)
                    .append("\" name=\"").append(name).append("\" value=\"YES\"").append(required).append("> ")
                    .append(Html.esc(f.label())).append("</label></div>");
        }
        return html.toString();
    }

    private static String hintHtml(Field f) {
        return f.hint().isEmpty() ? "" : "<div class=\"hint\">" + Html.esc(f.hint()) + "</div>";
    }

    /** Browser side: uppercase as the enrollee types, then review. The server repeats these rules. */
    /** Checks each required field as the person leaves it or types, and stops Review until they are filled. */
    private static final String LIVE_SCRIPT = """
        <style>
          .fmsg { font-size: 13px; margin-top: 4px; }
          .fmsg.err { color: #8a2a1e; }
          .fmsg.ok { color: #1f6b3a; }
          [data-live].bad { border: 2px solid #b3412f !important; background: #fff8f7; }
          [data-live].good { border: 2px solid #1f8a46 !important; }
        </style>
        <script>
          (function () {
            const form = document.getElementById('enrolleeForm');
            const fields = () => [...form.querySelectorAll('[required]')]
                .filter(el => el.type !== 'radio' && el.type !== 'checkbox' && !el.disabled);
            function labelText(el) {
              const l = document.querySelector('label[for="' + el.id + '"]');
              return (l ? l.textContent : el.name).replace(/\\*/g, '').trim();
            }
            function msgFor(el) {
              let m = el.parentElement.querySelector('.fmsg[data-for="' + el.id + '"]');
              if (!m) {
                m = document.createElement('div');
                m.className = 'fmsg';
                m.dataset.for = el.id;
                el.insertAdjacentElement('afterend', m);
              }
              return m;
            }
            function check(el) {
              const empty = el.value.trim() === '';
              const m = msgFor(el);
              el.dataset.live = '1';
              el.classList.toggle('bad', empty);
              el.classList.toggle('good', !empty);
              el.setAttribute('aria-invalid', empty ? 'true' : 'false');
              m.className = 'fmsg ' + (empty ? 'err' : 'ok');
              m.textContent = empty ? 'Enter ' + labelText(el).toLowerCase() + '.' : 'Looks good.';
              return !empty;
            }
            fields().forEach(el => {
              el.addEventListener('blur', () => check(el));
              el.addEventListener('input', () => { if (el.dataset.live) check(el); });
              el.addEventListener('change', () => { if (el.dataset.live) check(el); });
            });
            document.getElementById('reviewBtn').addEventListener('click', e => {
              const empty = fields().filter(el => !check(el));
              if (empty.length) {
                e.stopImmediatePropagation();
                empty[0].focus();
              }
            }, true);
          })();
        </script>
        """;

    private static final String SCRIPT = """
        <script>
        const rules = {
          name:   /[^A-Z\u00D1 .'\\-]/g,
          text:   /[^A-Z\u00D10-9 .,'()\\/\\-]/g,
          alnum:  /[^A-Z0-9]/g,
          digits: /[^0-9]/g,
          sy:     /[^0-9\\-]/g
        };
        document.querySelectorAll('input[data-rule]').forEach(el => {
          el.setAttribute('spellcheck', 'false');
          el.setAttribute('autocapitalize', 'characters');
          el.addEventListener('input', () => {
            const pos = el.selectionStart;
            let v = el.value.toUpperCase();
            const rule = rules[el.dataset.rule];
            if (rule) v = v.replace(rule, '');
            el.value = v;
            el.setSelectionRange(pos, pos);
          });
        });

        function esc(s) { return s.replace(/[&<>"]/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c])); }

        function labelFor(el) {
          const l = document.querySelector('label[for="' + el.id + '"]');
          return l ? l.textContent.trim() : el.name;
        }

        function buildReview() {
          let html = '', empty = 0;
          document.querySelectorAll('#enrolleeForm section').forEach(sec => {
            const title = sec.querySelector('h2') ? sec.querySelector('h2').textContent : '';
            const rows = [];
            const doneRadio = new Set();
            sec.querySelectorAll('input, select').forEach(el => {
              if (el.type === 'checkbox') {
                if (el.checked) rows.push([el.closest('label').textContent.trim(), 'Yes']);
                return;
              }
              if (el.type === 'radio') {
                if (doneRadio.has(el.name)) return;
                doneRadio.add(el.name);
                const wrap = el.closest('.qwrap');
                const checked = sec.querySelector('input[name="' + el.name + '"]:checked');
                rows.push([wrap.querySelector('.qlabel').textContent.trim(), checked ? checked.value : '']);
                return;
              }
              const value = el.tagName === 'SELECT'
                ? (el.selectedIndex > 0 ? el.value : '')
                : el.value.trim();
              rows.push([labelFor(el), value]);
            });
            if (!rows.length) return;
            html += '<h3 style="font-size:15px;margin:16px 0 6px;color:#01173d">' + esc(title) + '</h3><table style="width:100%;border-collapse:collapse">';
            rows.forEach(([k, v]) => {
              if (!v) empty++;
              html += '<tr style="border-bottom:1px solid #eee"><td style="padding:6px 8px 6px 0;width:42%;color:#5f6b66">' + esc(k) +
                '</td><td style="padding:6px 0;font-weight:600">' +
                (v ? esc(v) : '<span style="color:#b23b3b;font-weight:400">Empty</span>') + '</td></tr>';
            });
            html += '</table>';
          });
          document.getElementById('reviewBody').innerHTML = html;
          document.getElementById('reviewCount').textContent =
            empty + ' answer(s) are empty. Required answers are checked when you confirm.';
        }

        const track = document.getElementById('track');
        const electives = document.getElementById('electives');
        function fillElectives() {
          const list = ELECTIVES[track.value] || [];
          electives.innerHTML = '<option value="">Select</option>' + list.map(o => '<option>' + o + '</option>').join('');
          electives.disabled = list.length === 0;
        }
        track.addEventListener('change', fillElectives);
        fillElectives();

        document.getElementById('reviewBtn').addEventListener('click', () => {
          buildReview();
          document.getElementById('review').showModal();
        });
        document.getElementById('editBtn').addEventListener('click', () => document.getElementById('review').close());
        document.getElementById('confirmBtn').addEventListener('click', () => {
          document.getElementById('review').close();
          document.getElementById('enrolleeForm').requestSubmit();
        });
        </script>
        """;
}
