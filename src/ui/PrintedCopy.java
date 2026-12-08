package ui;

import model.EnrolleeForm;
import util.Html;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Map;

/**
 * The printed copy of the enrollment form, laid out like the paper Annex 1.
 * It is filled in from the saved answers. Only the print view uses this page.
 * Beginner tip: the paper's wording lives in this file; the answer names live in model/EnrolleeForm.java.
 */
public final class PrintedCopy {
    private PrintedCopy() {}

    private static final String STYLE = """
        <style>
          .paper { max-width: 820px; margin: 0 auto; background: #fff; padding: 16px 20px; color: #111; font-family: Arial, Helvetica, sans-serif; font-size: 12px; }
          .paper .title { text-align: center; margin: 6px 0 12px; }
          .paper .title b { display: block; font-size: 15px; }
          .paper .annex { float: right; text-align: right; font-size: 10px; font-weight: 700; }
          .paper h3 { font-size: 14px; margin: 12px 0 6px; }
          .paper .row { display: flex; flex-wrap: wrap; align-items: center; gap: 6px 12px; margin: 7px 0; }
          .paper .lab { font-weight: 700; margin-right: 4px; }
          .paper .cell { display: inline-block; width: 22px; height: 26px; border: 1px solid #333; margin-left: -1px; text-align: center; line-height: 26px; font-weight: 700; font-size: 13px; }
          .paper .sep { display: inline-block; width: 12px; text-align: center; font-weight: 700; }
          .paper .box { display: inline-block; width: 13px; height: 13px; border: 1px solid #333; text-align: center; line-height: 13px; font-size: 11px; font-weight: 700; vertical-align: middle; }
          .paper .tick { display: inline-flex; align-items: center; gap: 5px; white-space: nowrap; }
          .paper .line { display: block; border-bottom: 1px solid #333; min-height: 22px; padding: 3px 4px; font-weight: 700; text-transform: uppercase; }
          .paper .field { border: 1px solid #333; padding: 4px 6px; flex: 1; min-width: 120px; }
          .paper .field .lab { display: block; font-size: 10px; margin-bottom: 2px; }
          .paper .grid2 { display: grid; grid-template-columns: 1fr 1fr; gap: 8px 14px; }
          .paper .grid3 { display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 6px 12px; }
          .paper table.p { width: 100%; border-collapse: collapse; font-size: 12px; }
          .paper table.p td { border: 1px solid #333; padding: 5px 6px; vertical-align: top; }
          .paper table.p .head { font-weight: 700; background: #f2f2f2; }
          .paper table.p .val { display: block; font-weight: 700; text-transform: uppercase; min-height: 16px; }
          .paper .note { font-size: 11px; margin: 4px 0; }
          @media print {
            @page { size: 8.5in 13in; margin: 10mm; }
            header, .noprint { display: none !important; }
            main { box-shadow: none !important; margin: 0 !important; padding: 0 !important; }
            .paper { padding: 16px 20px; max-width: none; }
          }
        </style>
        """;

    /** The printed form with the saved answers filled in. */
    public static String render(String reference, Map<String, String> a) {
        return STYLE + "<div class=\"paper\">"
                + head()
                + "<div class=\"row\"><span class=\"lab\">1. School Year</span>"
                + cells(a.getOrDefault("sy", "").replace("-", ""), 8, true, 4, "sep")
                + "<span style=\"flex:1\"></span><span class=\"lab\">Learner Reference No. (LRN)? If applicable:</span></div>"
                + "<div class=\"row\" style=\"justify-content:flex-end\">" + cells(a.get("lrn"), 12, true) + "</div>"
                + "<div class=\"row\"><span class=\"lab\">2. Grade Level to Enroll:</span>"
                + "<span class=\"tick\"><span class=\"box\">" + mark(!digitsOf(a.get("grade")).isEmpty()) + "</span> Graded, specify Grade Level</span>"
                + cells(digitsOf(a.get("grade")), 2, true) + "</div>"
                + "<div class=\"row\"><span class=\"tick\"><span class=\"box\"></span> Non-Graded <i>(For Special Needs Education (SNEd) Only)</i></span></div>"
                + "<h3>3. Learner's Personal Information</h3>"
                + "<div class=\"field\" style=\"width:100%\"><span class=\"lab\">PSA Birth Certificate No. (If available upon registration)</span>" + line(a, "psa") + "</div>"
                + "<div class=\"grid2\" style=\"margin-top:8px\"><div>"
                + "<div class=\"lab\">Last Name</div>" + cells(a.get("last"), 24, false)
                + "<div class=\"lab\" style=\"margin-top:8px\">First Name</div>" + cells(a.get("first"), 24, false)
                + "<div class=\"lab\" style=\"margin-top:8px\">Middle Name</div>" + cells(a.get("middle"), 24, false)
                + "<div class=\"lab\" style=\"margin-top:8px\">Extension Name e.g. Jr., III (If applicable)</div>" + cells(a.get("ext"), 8, false)
                + "<div class=\"row\" style=\"margin-top:8px\"><span class=\"lab\">Belonging to any Indigenous Peoples (IP) Community/Indigenous Cultural Community?</span></div>"
                + "<div class=\"row\">" + pick(a, "ip", "YES", "Yes") + pick(a, "ip", "NO", "No") + "<span>If Yes, please specify:</span>" + line(a, "ip_specify") + "</div>"
                + "<div class=\"row\"><span class=\"lab\">Is your family a beneficiary of 4Ps?</span>" + pick(a, "fourps", "YES", "Yes") + pick(a, "fourps", "NO", "No") + "</div>"
                + "<div class=\"row\"><span>If Yes, please write the 4Ps Household ID Number</span></div>"
                + "<div class=\"row\">" + cells(a.get("fourps_id"), 12, true) + "</div>"
                + "</div><div>"
                + "<div class=\"lab\">Birthdate (mm/dd/yyyy)</div>" + birthdate(a.get("bday"))
                + "<div class=\"row\"><span class=\"lab\">Age</span>" + cells(ageOf(a.get("bday")), 2, true)
                + "<span class=\"lab\" style=\"margin-left:18px\">Sex</span>" + pick(a, "sex", "MALE", "Male") + pick(a, "sex", "FEMALE", "Female") + "</div>"
                + "<div class=\"field\" style=\"margin-top:8px\"><span class=\"lab\">Place of Birth (Municipality/City)</span>" + line(a, "pob") + "</div>"
                + "<div class=\"field\" style=\"margin-top:8px\"><span class=\"lab\">Religion</span>" + line(a, "religion") + "</div>"
                + "<div class=\"field\" style=\"margin-top:8px\"><span class=\"lab\">Mother Tongue</span>" + line(a, "tongue") + "</div>"
                + "</div></div>"
                + addressTable("Current Address", "cur_", a, null)
                + "<h3>Permanent Address <span style=\"font-weight:400\">Same with your Current Address?</span> "
                + pick(a, "perm_same", "YES", "Yes") + pick(a, "perm_same", "NO", "No") + " <span style=\"font-weight:400\">If Yes, proceed to item 4</span></h3>"
                + addressTable("", "perm_", a, a.get("perm_same"))
                + parents(a)
                + "<h3>5. Is the Learner under the Special Needs Education Program?</h3>"
                + "<div class=\"row\">" + pick(a, "sned", "YES", "Yes") + pick(a, "sned", "NO", "No") + "</div>"
                + "<div class=\"note\">If Yes, check only 1, either from a1 or a2</div>"
                + "<table class=\"p\"><tr><td class=\"head\">a1. With Diagnosis from Licensed Medical Specialist</td></tr><tr><td><div class=\"grid2\">"
                + checks(a, "dx", EnrolleeForm.DIAGNOSIS)
                + "</div></td></tr><tr><td class=\"head\">a2. With Manifestations</td></tr><tr><td><div class=\"grid2\">"
                + checks(a, "mf", EnrolleeForm.MANIFESTATIONS)
                + "</div></td></tr></table>"
                + "<div class=\"row\" style=\"margin-top:8px\"><span class=\"lab\">b. Does the Learner have a PWD ID?</span>"
                + pick(a, "pwd", "YES", "Yes") + pick(a, "pwd", "NO", "No") + "</div>"
                + "<h3>6. For Returning Learner (Balik-Aral) and those who will Transfer/Move In</h3>"
                + "<table class=\"p\"><tr><td style=\"width:50%\">Last Grade Level Completed<span class=\"val\">" + esc(a.get("last_grade")) + "</span></td>"
                + "<td>Last School Year Completed<span class=\"val\">" + esc(a.get("last_sy")) + "</span></td></tr>"
                + "<tr><td>Last School Attended<span class=\"val\">" + esc(a.get("last_school")) + "</span></td>"
                + "<td>School ID " + cells(a.get("school_id"), 6, true) + "</td></tr></table>"
                + "<h3>7. For Learner in Senior High School</h3>"
                + "<table class=\"p\"><tr><td>Semester " + pick(a, "sem", "1ST", "1st") + pick(a, "sem", "2ND", "2nd") + "</td></tr>"
                + "<tr><td>Track<span class=\"val\">" + esc(a.get("track")) + "</span></td></tr>"
                + "<tr><td>Electives<span class=\"val\">" + esc(a.get("electives")) + "</span></td></tr></table>"
                + "<h3>8. If the school will implement other distance learning modalities aside from face-to-face instruction, what would you prefer for your child? "
                + "<span style=\"font-weight:400\">Check all that applies:</span></h3>"
                + "<table class=\"p\"><tr><td><div class=\"grid3\">" + checks(a, "modal", EnrolleeForm.MODALITIES) + "</div></td></tr></table>"
                + "<p class=\"note\" style=\"margin-top:14px\">I hereby certify that the above information given are true and correct to the best of my knowledge and I allow the Department of Education to use my child's details to create and/or update his/her learner profile in the Learner Information System.</p>"
                + "<p class=\"note\">The information herein shall be treated as confidential in compliance with the Data Privacy Act of 2012.</p>"
                + "<div class=\"grid2\" style=\"margin-top:18px\">"
                + "<div><span class=\"line\" style=\"text-align:center\">" + esc(a.get("signer")) + "</span><div style=\"text-align:center\">Signature Over Printed Name of Parent/Guardian</div></div>"
                + "<div><span class=\"line\" style=\"text-align:center\">" + LocalDate.now() + "</span><div style=\"text-align:center\">Date</div></div>"
                + "</div>"
                + "<p class=\"note\" style=\"margin-top:14px\">Reference No. " + esc(reference) + "</p>"
                + "</div>";
    }

    private static String head() {
        return "<div class=\"annex\">Revised as of 02/12/2024<br>ANNEX 1</div>"
                + "<div class=\"title\"><small>(Enclosure No. 1 to DepEd Memorandum No. 032, s. 2024)</small>"
                + "<b>BASIC EDUCATION ENROLLMENT FORM</b><small>THIS FORM IS NOT FOR SALE</small></div>"
                + "<p class=\"note\"><i>Instructions: Print legibly all information required in CAPITAL letters and check all appropriate boxes. "
                + "Submit accomplished form to the Person-in-Charge/Registrar/Class Adviser. Use black or blue pen only.</i></p>";
    }

    private static String addressTable(String title, String p, Map<String, String> a, String same) {
        boolean copy = "YES".equals(same);
        String table = "<table class=\"p\"><tr>"
                + "<td style=\"width:25%\">House No.<span class=\"val\">" + esc(pick2(a, p + "house", copy, "cur_house")) + "</span></td>"
                + "<td style=\"width:35%\">Sitio/Street Name<span class=\"val\">" + esc(pick2(a, p + "street", copy, "cur_street")) + "</span></td>"
                + "<td>Barangay<span class=\"val\">" + esc(pick2(a, p + "brgy", copy, "cur_brgy")) + "</span></td></tr>"
                + "<tr><td>Municipality/City<span class=\"val\">" + esc(pick2(a, p + "city", copy, "cur_city")) + "</span></td>"
                + "<td>Province<span class=\"val\">" + esc(pick2(a, p + "province", copy, "cur_province")) + "</span></td>"
                + "<td>Country<span class=\"val\">PHILIPPINES</span></td></tr>"
                + "<tr><td colspan=\"2\">Zip Code " + cells(pick2(a, p + "zip", copy, "cur_zip"), 4, true) + "</td><td></td></tr></table>";
        return title.isEmpty() ? table : "<h3>" + title + "</h3>" + table;
    }

    private static String parents(Map<String, String> a) {
        return "<h3>4. Parent's/Guardian's Information</h3><table class=\"p\">"
                + parentRow("Father's Name", "father_", a)
                + parentRow("Mother's Maiden Name", "mother_", a)
                + parentRow("Legal Guardian's Name", "guardian_", a)
                + "</table>";
    }

    private static String parentRow(String title, String p, Map<String, String> a) {
        return "<tr><td colspan=\"4\" class=\"head\">" + title + "</td></tr>"
                + "<tr><td style=\"width:30%\">Last Name<span class=\"val\">" + esc(a.get(p + "last")) + "</span></td>"
                + "<td style=\"width:25%\">First Name<span class=\"val\">" + esc(a.get(p + "first")) + "</span></td>"
                + "<td>Middle Name<span class=\"val\">" + esc(a.get(p + "middle")) + "</span></td>"
                + "<td style=\"width:20%\">Contact Number<span class=\"val\">" + esc(a.get(p + "phone")) + "</span></td></tr>";
    }

    /** One box per character. The text is capitals; digit boxes take numbers only. */
    private static String cells(String value, int n, boolean digits) {
        return cells(value, n, digits, 0, "");
    }

    private static String cells(String value, int n, boolean digits, int gapAt, String gapClass) {
        String v = value == null ? "" : value;
        StringBuilder out = new StringBuilder("<span style=\"display:inline-flex\">");
        for (int i = 0; i < n; i++) {
            if (gapAt > 0 && i == gapAt) out.append("<span class=\"sep\">&ndash;</span>");
            String c = i < v.length() ? String.valueOf(v.charAt(i)) : "";
            out.append("<span class=\"cell\">").append(esc(c)).append("</span>");
        }
        return out.append("</span>").toString();
    }

    private static String birthdate(String bday) {
        String v = bday == null ? "" : bday;
        String mm = v.length() >= 10 ? v.substring(5, 7) : "";
        String dd = v.length() >= 10 ? v.substring(8, 10) : "";
        String yyyy = v.length() >= 4 ? v.substring(0, 4) : "";
        return "<div class=\"row\">" + cells(mm, 2, true) + "<span class=\"sep\">/</span>"
                + cells(dd, 2, true) + "<span class=\"sep\">/</span>" + cells(yyyy, 4, true) + "</div>";
    }

    private static String ageOf(String bday) {
        try {
            return String.valueOf(Period.between(LocalDate.parse(bday), LocalDate.now()).getYears());
        } catch (Exception e) {
            return "";
        }
    }

    private static String digitsOf(String text) {
        return text == null ? "" : text.replaceAll("[^0-9]", "");
    }

    private static String line(Map<String, String> a, String name) {
        return "<span class=\"line\">" + esc(a.get(name)) + "</span>";
    }

    /** A box that shows a mark when the answer equals the value. */
    private static String pick(Map<String, String> a, String name, String value, String label) {
        return "<span class=\"tick\"><span class=\"box\">" + mark(value.equals(a.get(name))) + "</span>" + esc(label) + "</span>";
    }

    private static String checks(Map<String, String> a, String prefix, List<String> labels) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < labels.size(); i++) {
            boolean on = "YES".equals(a.get(prefix + i));
            out.append("<span class=\"tick\"><span class=\"box\">").append(mark(on)).append("</span>")
                    .append(esc(labels.get(i))).append("</span>");
        }
        return out.toString();
    }

    private static String mark(boolean on) {
        return on ? "X" : "";
    }

    /** Address values: the permanent address copies the current one when "same" is ticked. */
    private static String pick2(Map<String, String> a, String name, boolean copy, String fromName) {
        return copy ? a.getOrDefault(fromName, "") : a.getOrDefault(name, "");
    }

    private static String esc(String s) {
        return Html.esc(s == null ? "" : s);
    }
}
