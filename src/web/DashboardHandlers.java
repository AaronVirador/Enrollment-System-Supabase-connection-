package web;

import dao.DocumentDao;
import dao.DocumentDao.Document;
import dao.EnrollmentDao;
import dao.EnrollmentDao.Enrollment;
import dao.SectionDao;
import dao.UpcomingStudentDao;
import dao.SchoolYearDao;
import model.EnrolleeForm;
import model.Section;
import ui.AdminPage;
import ui.AdviserPage;
import ui.EnrolleePage;
import ui.RegistrarPage;
import util.Multipart;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Opens each dashboard page. The page content lives in the ui package. */
public final class DashboardHandlers {
    private static final long MAX_UPLOAD_BYTES = 10L * 1024 * 1024;
    private static final List<String> ALLOWED_TYPES = List.of("pdf", "jpg", "jpeg", "png");

    public void root(Ctx c) throws Exception {
        if (c.user() == null) c.redirect("/login");
        else c.redirect(c.user().role().home());
    }

    public void enrollee(Ctx c) throws Exception {
        c.html(200, EnrolleePage.render(c.user()));
    }

    /** The school-year page: open or close a school year, and move the Grade 11 roster students up. */
    public void schoolYears(Ctx c) throws Exception {
        String adminId = c.user().id();
        Optional<String> open = SchoolYearDao.openYear(adminId);
        List<SchoolYearDao.Candidate> waiting = open.isPresent()
                ? SchoolYearDao.candidates(open.get(), adminId) : List.of();
        c.html(200, AdminPage.schoolYears(c.user(), SchoolYearDao.all(adminId), waiting, c.param("done")));
    }

    public void openSchoolYear(Ctx c) throws Exception {
        String year = c.param("year").trim();
        if (SchoolYearDao.isYear(year)) SchoolYearDao.open(year, c.user().id());
        c.redirect("/admin/school-years?done=opened");
    }

    public void closeSchoolYear(Ctx c) throws Exception {
        String year = c.param("year").trim();
        if (SchoolYearDao.isYear(year)) SchoolYearDao.close(year, c.user().id());
        c.redirect("/admin/school-years?done=closed");
    }

    /** Moves every waiting Grade 11 roster student to Grade 12 in the open school year. */
    public void moveToGrade12(Ctx c) throws Exception {
        Optional<String> open = SchoolYearDao.openYear(c.user().id());
        if (open.isPresent()) SchoolYearDao.moveToGrade12(open.get(), c.user().id());
        c.redirect("/admin/school-years?done=moved");
    }

    /** Fills the LRN for a roster student. Returns only the LRN, and only when the name and birthdate match one student. */
    public void enrolleeLookup(Ctx c) throws Exception {
        String lrn = UpcomingStudentDao.findLrn(c.param("last"), c.param("first"), c.param("bday")).orElse(null);
        c.send(200, "application/json; charset=UTF-8",
                ("{\"lrn\":" + (lrn == null ? "null" : "\"" + lrn + "\"") + "}").getBytes(StandardCharsets.UTF_8));
    }

    /** Checks the submitted form, saves it as PENDING, and shows the printed copy. */
    public void enrolleeSubmit(Ctx c) throws Exception {
        Map<String, String> answers = EnrolleeForm.read(c::param);
        List<String> errors = EnrolleeForm.check(answers);
        if (errors.isEmpty()) {
            Optional<Enrollment> saved = EnrollmentDao.save(answers);
            if (saved.isPresent()) {
                c.html(200, EnrolleePage.confirmation(c.user(), saved.get().reference(), answers));
                return;
            }
            errors = List.of("This LRN already has a submitted enrollment form. Please check the LRN.");
        }
        c.html(400, EnrolleePage.errors(c.user(), errors));
    }

    public void admin(Ctx c) throws Exception {
        c.html(200, AdminPage.dashboard(c.user(), EnrollmentDao.all(), SectionDao.all(),
                c.param("sy"), c.param("q")));
    }

    public void adminEnrollees(Ctx c) throws Exception {
        String ref = c.param("ref");
        Optional<Enrollment> selected = ref.isEmpty() ? Optional.empty() : EnrollmentDao.findByReference(ref);
        c.html(200, AdminPage.enrollees(c.user(), EnrollmentDao.all(), SectionDao.all(), "", selected));
    }

    /** The printable record of one approved student. */
    public void printRecord(Ctx c) throws Exception {
        Optional<Enrollment> e = EnrollmentDao.findByReference(c.param("ref"))
                .filter(x -> "APPROVED".equals(x.status()));
        if (e.isEmpty()) c.redirect("/admin/enrollees");
        else c.html(200, AdminPage.record(c.user(), e.get(), sectionOf(e.get())));
    }

    public void adminAdvisers(Ctx c) throws Exception {
        c.html(200, AdminPage.advisers(c.user(), SectionDao.all(), EnrollmentDao.all(), ""));
    }

    /** Adds a section, then seats the students waiting for its grade and electives. */
    public void createSection(Ctx c) throws Exception {
        int grade = EnrollmentDao.gradeNumber(c.param("grade"));
        String error;
        try {
            error = SectionDao.create(grade, c.param("room"), c.param("electives"), Integer.parseInt(c.param("capacity").trim()));
        } catch (NumberFormatException e) {
            error = "Seating capacity must be a number.";
        }
        if (error == null) {
            EnrollmentDao.seatWaitlisted(grade, c.param("electives"));
            c.redirect("/admin/advisers");
        } else {
            c.html(409, AdminPage.advisers(c.user(), SectionDao.all(), EnrollmentDao.all(), error));
        }
    }

    /** Removes a section, but only when no student is seated in it. */
    public void removeSection(Ctx c) throws Exception {
        int id = parseId(c.param("id"));
        String error = null;
        if (!EnrollmentDao.inSection(id).isEmpty()) {
            error = "This section has students. Remove them from the section first.";
        } else {
            error = SectionDao.remove(id);
        }
        if (error == null) {
            c.redirect("/admin/advisers");
        } else {
            c.html(409, AdminPage.advisers(c.user(), SectionDao.all(), EnrollmentDao.all(), error));
        }
    }

    /** Renames one of the student's document cards. */
    public void renameDocument(Ctx c) throws Exception {
        String lrn = c.param("lrn");
        Optional<Enrollment> e = approvedStudent(lrn);
        Optional<Document> d = DocumentDao.find(parseId(c.param("doc")));
        if (e.isEmpty() || d.isEmpty() || !d.get().lrn().equals(lrn)) {
            c.redirect("/adviser");
            return;
        }
        String name = c.param("name").trim();
        if (name.isEmpty()) {
            c.html(400, AdviserPage.studentForm(c.user(), e.get(), sectionOf(e.get()),
                    DocumentDao.forStudent(lrn), resultState(c.user(), e.get()), "Type a name for the card."));
            return;
        }
        DocumentDao.rename(d.get().id(), name);
        c.redirect(studentUrl(lrn));
    }

    /** Deletes one of the student's document cards with its link and file. */
    public void deleteDocument(Ctx c) throws Exception {
        String lrn = c.param("lrn");
        Optional<Enrollment> e = approvedStudent(lrn);
        Optional<Document> d = DocumentDao.find(parseId(c.param("doc")));
        if (e.isEmpty() || d.isEmpty() || !d.get().lrn().equals(lrn)) {
            c.redirect("/adviser");
            return;
        }
        DocumentDao.delete(d.get().id());
        c.redirect(studentUrl(lrn));
    }

    /** Saves the typed adviser name for one section, or shows why it could not be saved. */
    public void assignAdviser(Ctx c) throws Exception {
        String error = SectionDao.assign(parseId(c.param("id")), c.param("adviser"));
        if (error == null) {
            c.redirect("/admin/advisers");
        } else {
            c.html(409, AdminPage.advisers(c.user(), SectionDao.all(), EnrollmentDao.all(), error));
        }
    }

    public void adviser(Ctx c) throws Exception {
        String q = c.param("q");
        c.html(200, AdviserPage.render(c.user(), q, SectionDao.search(q)));
    }

    /** One section with its approved students. */
    public void adviserSection(Ctx c) throws Exception {
        Optional<Section> section = SectionDao.find(parseId(c.param("id")));
        if (section.isEmpty()) c.redirect("/adviser");
        else c.html(200, AdviserPage.renderSection(c.user(), section.get(),
                EnrollmentDao.inSection(section.get().id())));
    }

    /** One approved student's document cards. */
    public void adviserStudent(Ctx c) throws Exception {
        Optional<Enrollment> e = approvedStudent(c.param("lrn"));
        if (e.isEmpty()) c.redirect("/adviser");
        else c.html(200, AdviserPage.studentForm(c.user(), e.get(), sectionOf(e.get()),
                DocumentDao.forStudent(e.get().lrn()), resultState(c.user(), e.get()), ""));
    }

    /** Adds a document card with the name the adviser typed. */
    public void addDocument(Ctx c) throws Exception {
        String lrn = c.param("lrn");
        Optional<Enrollment> e = approvedStudent(lrn);
        if (e.isEmpty()) {
            c.redirect("/adviser");
            return;
        }
        String name = c.param("name").trim().replaceAll(" +", " ");
        if (name.isEmpty()) {
            c.html(400, AdviserPage.studentForm(c.user(), e.get(), sectionOf(e.get()),
                    DocumentDao.forStudent(lrn), resultState(c.user(), e.get()), "Type a name for the document."));
            return;
        }
        DocumentDao.add(lrn, name);
        c.redirect(studentUrl(lrn));
    }

    /** Saves an uploaded file to one document card. */
    public void uploadDocument(Ctx c) throws Exception {
        Multipart form = c.multipart();
        String lrn = form.fields.getOrDefault("lrn", "");
        Optional<Enrollment> e = approvedStudent(lrn);
        if (e.isEmpty()) {
            c.redirect("/adviser");
            return;
        }
        DocumentDao.forStudent(lrn); // make sure the standard cards exist before checking the card id
        int id = parseId(form.fields.getOrDefault("doc", ""));
        Multipart.FilePart file = form.files.get("file");
        String error = uploadProblem(file, id, lrn);
        if (error != null) {
            c.html(400, AdviserPage.studentForm(c.user(), e.get(), sectionOf(e.get()),
                    DocumentDao.forStudent(lrn), resultState(c.user(), e.get()), error));
            return;
        }
        DocumentDao.saveFile(id, file.filename(), file.data());
        c.redirect(studentUrl(lrn));
    }

    /** Opens an uploaded file in the browser. */
    public void viewDocument(Ctx c) throws Exception {
        Optional<Document> d = DocumentDao.find(parseId(c.param("id")));
        if (d.isEmpty() || d.get().file() == null) {
            c.redirect("/adviser");
            return;
        }
        Path file = d.get().file();
        c.send(200, contentType(file.getFileName().toString()), Files.readAllBytes(file));
    }

    /** The registrar's page: the forms to check, and the one picked on the left. */
    public void registrar(Ctx c) throws Exception {
        String ref = c.param("ref");
        Optional<Enrollment> selected = ref.isEmpty() ? Optional.empty() : EnrollmentDao.findByReference(ref);
        c.html(200, RegistrarPage.render(c.user(), EnrollmentDao.all(), selected, ""));
    }

    /** Every section, read only. */
    public void registrarSections(Ctx c) throws Exception {
        c.html(200, RegistrarPage.sections(c.user(), SectionDao.all()));
    }

    /** One section's students, read only. */
    public void registrarSection(Ctx c) throws Exception {
        Optional<Section> section = SectionDao.find(parseId(c.param("id")));
        if (section.isEmpty()) c.redirect("/registrar/sections");
        else c.html(200, RegistrarPage.section(c.user(), section.get(), EnrollmentDao.inSection(section.get().id())));
    }

    /** One approved student's documents and the adviser's links, read only. */
    public void registrarDocuments(Ctx c) throws Exception {
        Optional<Enrollment> e = approvedStudent(c.param("lrn"));
        if (e.isEmpty()) c.redirect("/registrar/sections");
        else c.html(200, RegistrarPage.documents(c.user(), sectionOf(e.get()), e.get(),
                DocumentDao.forStudent(e.get().lrn())));
    }

    /** The registrar ticks requirements and marks the form complete or incomplete. */
    public void checkRequirements(Ctx c) throws Exception {
        String ref = c.param("ref");
        Set<String> received = new HashSet<>();
        for (int i = 0; i < EnrollmentDao.REQUIREMENTS.size(); i++) {
            if (!c.param("req" + i).isEmpty()) received.add(EnrollmentDao.REQUIREMENTS.get(i));
        }
        String error = EnrollmentDao.checkRequirements(ref, received, c.param("decision"), c.param("reason"));
        if (error == null) {
            c.redirect("/registrar?ref=" + URLEncoder.encode(ref, StandardCharsets.UTF_8));
        } else {
            Optional<Enrollment> selected = EnrollmentDao.findByReference(ref);
            c.html(409, RegistrarPage.render(c.user(), EnrollmentDao.all(), selected, error));
        }
    }

    /** Saves a pasted link (for example an Excel or Google Sheets link) on one document card. */
    public void linkDocument(Ctx c) throws Exception {
        String lrn = c.param("lrn");
        Optional<Enrollment> e = approvedStudent(lrn);
        if (e.isEmpty()) {
            c.redirect("/adviser");
            return;
        }
        DocumentDao.forStudent(lrn); // make sure the standard cards exist before checking the card id
        int id = parseId(c.param("doc"));
        String link = c.param("link").trim();
        String error = linkProblem(link, id, lrn);
        if (error != null) {
            c.html(400, AdviserPage.studentForm(c.user(), e.get(), sectionOf(e.get()),
                    DocumentDao.forStudent(lrn), resultState(c.user(), e.get()), error));
            return;
        }
        DocumentDao.saveLink(id, link);
        c.redirect(studentUrl(lrn) + "&saved=" + id);
    }

    private static String linkProblem(String link, int id, String lrn) {
        if (!link.matches("https?://\\S+")) return "Paste a full link that starts with https://";
        if (DocumentDao.find(id).filter(d -> d.lrn().equals(lrn)).isEmpty()) return "That document card was not found.";
        return null;
    }

    /** Returns the reason an upload is refused, or null when it can be saved. */
    private static String uploadProblem(Multipart.FilePart file, int id, String lrn) {
        if (file == null || file.data().length == 0) return "Choose a file to upload.";
        String name = file.filename().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        if (dot < 0 || !ALLOWED_TYPES.contains(name.substring(dot + 1))) return "Upload a PDF, JPG or PNG file.";
        if (file.data().length > MAX_UPLOAD_BYTES) return "The file is larger than 10 MB.";
        if (DocumentDao.find(id).filter(d -> d.lrn().equals(lrn)).isEmpty()) return "That document card was not found.";
        return null;
    }

    private static String contentType(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".png")) return "image/png";
        return "image/jpeg";
    }

    /** Only approved students can be opened from the adviser pages. */
    private static Optional<Enrollment> approvedStudent(String lrn) {
        return EnrollmentDao.findByLrn(lrn).filter(e -> "APPROVED".equals(e.status()));
    }

    /** The adviser's Grade 11 result, saved only while the admin has marking on for that school year. */
    public void setResult(Ctx c) throws Exception {
        String lrn = c.param("lrn");
        Optional<Enrollment> e = approvedStudent(lrn);
        if (e.isEmpty()) {
            c.redirect("/adviser");
            return;
        }
        String result = c.param("result");
        if (!result.equals("PASSED") && !result.equals("DID_NOT_PASS")) {
            c.redirect(studentUrl(lrn));
            return;
        }
        dao.ResultDao.State now = resultState(c.user(), e.get());
        if (!now.open()) {
            c.html(400, AdviserPage.studentForm(c.user(), e.get(), sectionOf(e.get()),
                    DocumentDao.forStudent(lrn), now, "Results marking is off for this school year."));
            return;
        }
        dao.ResultDao.set(c.user().id(), lrn, e.get().schoolYear(), result);
        c.redirect(studentUrl(lrn));
    }

    private static dao.ResultDao.State resultState(model.User user, Enrollment e) {
        try {
            return dao.ResultDao.forStudent(user.id(), e.lrn(), e.schoolYear());
        } catch (java.sql.SQLException ex) {
            throw new IllegalStateException("Could not read the results", ex);
        }
    }

    private static Optional<Section> sectionOf(Enrollment e) {
        return SectionDao.find(e.sectionId());
    }

    private static String studentUrl(String lrn) {
        return "/adviser/student?lrn=" + URLEncoder.encode(lrn, StandardCharsets.UTF_8);
    }

    /** Returns -1 for a missing or bad number, which matches no section. */
    private static int parseId(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
