package model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Eastian's help text for the enrollee form. Fixed wording, not generated: each question has an explanation
 * and an optional example. Keys are field names; checkbox groups use their prefix (dx, mf, modal).
 */
public final class EastianHelp {
    private EastianHelp() {}

    /** One explanation, and an optional example shown only when the student asks for one. */
    public record Help(String explain, String example) {}

    private static final Map<String, Help> FIELDS = new LinkedHashMap<>();
    private static final Map<String, Help> OPTIONS = new LinkedHashMap<>();

    private static void f(String key, String explain, String example) { FIELDS.put(key, new Help(explain, example)); }
    private static void o(String key, String explain) { OPTIONS.put(key, new Help(explain, "")); }

    static {
        f("sy", "The school year you are enrolling for. It is already set to 2026-2027, so leave it as it is.", "");
        f("grade", "The grade you are moving into. Choose Grade 11 if you just finished Grade 10, or Grade 12 if you finished Grade 11.", "");
        f("lrn", "A 12-digit number given to every student by the Department of Education. It is usually on your report card or previous school records. Type it with no spaces or dashes.",
                "12 digits, no spaces. This is a format only; use the number from your own records.");
        f("psa", "The number printed on your PSA (Philippine Statistics Authority) birth certificate. If you do not have it yet, leave this blank and tell your registrar.", "");
        f("last", "Your family name, as written on your birth certificate.", "");
        f("first", "Your given name, as written on your birth certificate.", "");
        f("middle", "Your mother's family name, as written on your birth certificate. If you have no middle name, leave it blank.", "");
        f("ext", "A suffix such as Jr., Sr., or III, only if it is part of your name. Otherwise choose NONE.", "");
        f("bday", "The day you were born, as written on your birth certificate.", "");
        f("sex", "Choose the sex written on your birth certificate.", "");
        f("pob", "The town or city where you were born.", "Quezon City");
        f("religion", "The religion you practice. If you do not practice one, you may leave this blank.", "");
        f("tongue", "The language your mother first learned to speak, often the one used at home.", "Cebuano");
        f("ip", "Choose YES if you or your family belong to an Indigenous Peoples group, a community whose families have lived in the area for generations and keep their own culture. Otherwise choose NO.", "");
        f("ip_specify", "Only if you chose YES above. Write the name of your IP group.", "Aeta");
        f("fourps", "4Ps is the national government's cash aid program for low-income families with children in school. Choose YES if your family receives 4Ps payments.", "");
        f("fourps_id", "Only if your family is a 4Ps beneficiary. The ID number is on the 4Ps card or the family's 4Ps records. If you do not know it, leave it blank.", "");
        f("cur_house", "The house number of your home, if it has one. Leave blank if there is none.", "");
        f("cur_street", "The name of your street, or your sitio if you live in a rural area.", "");
        f("cur_brgy", "The smallest local government area where you live. Your address on a utility bill or barangay ID shows it.", "");
        f("cur_city", "The town or city where you currently live.", "");
        f("cur_province", "The province where you currently live.", "");
        f("cur_zip", "The 4-digit postal code of your area. You can find it on a letter or your barangay's records.", "");
        f("perm_same", "Tick this if your permanent address is the same as your current address. If it is different, leave it unticked and fill in the fields below.", "");
        f("perm_house", "The house number of your permanent home. Fill these only if the address is different from your current address.", "");
        f("perm_street", "The street or sitio of your permanent home.", "");
        f("perm_brgy", "The barangay of your permanent home.", "");
        f("perm_city", "The town or city of your permanent home.", "");
        f("perm_province", "The province of your permanent home.", "");
        f("perm_zip", "The 4-digit postal code of your permanent home.", "");
        f("father_last", "Your father's family name. If you do not have a father listed, leave these blank.", "");
        f("father_first", "Your father's given name.", "");
        f("father_middle", "Your father's middle name.", "");
        f("father_phone", "Your father's mobile number, in the format 09XXXXXXXXX (11 digits). The school may call this number about you.", "09 followed by 9 digits");
        f("mother_last", "Your mother's family name, using her maiden (birth) surname, the name she had before marriage.", "");
        f("mother_first", "Your mother's given name.", "");
        f("mother_middle", "Your mother's middle name.", "");
        f("mother_phone", "Your mother's mobile number, in the format 09XXXXXXXXX (11 digits).", "09 followed by 9 digits");
        f("guardian_last", "Only if someone other than your parents is legally responsible for you, such as an aunt, uncle, or grandparent who has custody. Otherwise leave blank.", "");
        f("guardian_first", "Your guardian's given name.", "");
        f("guardian_middle", "Your guardian's middle name.", "");
        f("guardian_phone", "Your guardian's mobile number, in the format 09XXXXXXXXX (11 digits).", "09 followed by 9 digits");
        f("sned", "SNED (Special Needs Education) is for learners with a learning difference, such as a disability or a condition that affects learning. Choose YES only if a medical or learning specialist has diagnosed you. Otherwise choose NO.", "");
        f("pwd", "A PWD (Persons with Disability) ID is issued by the local government. Choose YES only if you have one.", "");
        f("dx", "Tick any diagnosis that a licensed medical or learning specialist has given you, such as ADHD or Autism Spectrum Disorder. If none apply, leave them unticked.", "");
        f("mf", "Tick the difficulties you have noticed in school or daily life, such as difficulty hearing or difficulty communicating. Leave them unticked if none apply.", "");
        f("last_grade", "The last grade you finished at your previous school. Leave this blank if you are a new learner.", "");
        f("last_sy", "The school year you finished that grade, for example 2024-2025. Leave blank if you are a new learner.", "2024-2025");
        f("last_school", "The name of your previous school. Leave blank if you are a new learner.", "");
        f("school_id", "The 6-digit ID number of your previous school, if you know it. Leave blank if you do not.", "");
        f("sem", "Choose 1ST for the first half of the school year, or 2ND for the second half. Ask your registrar if you are not sure which one applies to you.", "");
        f("track", "The senior high school track you want. Academic prepares you for college. TechPro prepares you for work and technical skills.", "");
        f("electives", "The subject you want to take as an elective. The list changes with your track. Choose the one you are most interested in. Availability depends on the school.", "");
        f("modal", "How you would like to learn if it is not face-to-face. Blended mixes in-school and home learning. Modular means printed or digital lessons. Online means lessons on the internet. Tick the ones you prefer, or leave them unticked if you learn in person.", "");
        f("cert", "Tick this only after you have read the form and confirmed that everything is true and correct to the best of your knowledge.", "");
        f("signer", "Type the full name of your parent or guardian, exactly as they would sign it. This confirms that they agree with what you filled in.", "");

        o("Academic", "Prepares you for college, with more subjects in science, math, and business.");
        o("TechPro", "Prepares you for work and technical skills, with hands-on training that can lead to a certificate.");
        o("Biology", "The study of living things, from cells to ecosystems. Good if you are interested in health, nursing, or the environment.");
        o("Chemistry", "The study of substances and how they change. Good if you are interested in science, medicine, or engineering.");
        o("ABM", "ABM stands for Accountancy, Business and Management. It covers the basics of money, business, and how companies are run. Good if you are interested in business, accounting, or management.");
        o("Computer Programming", "Learn to write code to build apps, websites, and programs.");
        o("Computer Systems Servicing", "Learn to install, repair, and maintain computers and networks.");
        o("Cookery", "Learn cooking and food preparation skills, with training in kitchen safety and hygiene.");
        o("Drafting", "Learn technical drawing for buildings, machines, and products.");
    }

    /** The help for a field name (checkbox groups use their prefix), or null if there is none. */
    public static Help forField(String name) {
        String key = name.replaceAll("\\d+$", "");
        return FIELDS.getOrDefault(name, FIELDS.get(key));
    }

    /** All help as JSON for the browser: fields by name and options by label. */
    public static String json() {
        StringBuilder b = new StringBuilder("{\"fields\":{");
        boolean first = true;
        for (Map.Entry<String, Help> e : FIELDS.entrySet()) {
            if (!first) b.append(',');
            first = false;
            b.append(entry(e.getKey(), e.getValue()));
        }
        b.append("},\"options\":{");
        first = true;
        for (Map.Entry<String, Help> e : OPTIONS.entrySet()) {
            if (!first) b.append(',');
            first = false;
            b.append(entry(e.getKey(), e.getValue()));
        }
        return b.append("}}").toString();
    }

    private static String entry(String key, Help h) {
        return "\"" + esc(key) + "\":{\"e\":\"" + esc(h.explain()) + "\",\"x\":\"" + esc(h.example()) + "\"}";
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
