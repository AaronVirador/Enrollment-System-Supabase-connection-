package dao;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The document cards for each student. The adviser adds cards by name and uploads one file to each card.
 * shortcut: cards live in memory and files go in the uploads folder; move both to database tables
 * once the database owns this data.
 */
public final class DocumentDao {
    private DocumentDao() {}

    /** One card. file is null until a file is uploaded to it. */
    public record Document(int id, String lrn, String name, String fileName, Path file, String link) {}

    private static final List<String> STANDARD = List.of("Form 137 (Permanent Record)", "Report card (Grade 10)",
            "PSA birth certificate", "Medical record", "Good moral certificate");
    private static final Path UPLOADS = Path.of("uploads");
    private static final List<Document> DOCS = new ArrayList<>();
    private static int nextId = 1;

    /** The student's cards. The standard cards are created the first time they are needed. */
    public static synchronized List<Document> forStudent(String lrn) {
        if (DOCS.stream().noneMatch(d -> d.lrn().equals(lrn))) {
            for (String name : STANDARD) DOCS.add(new Document(nextId++, lrn, name, "", null, ""));
        }
        return DOCS.stream().filter(d -> d.lrn().equals(lrn)).toList();
    }

    /** Adds a card the adviser named. */
    public static synchronized void add(String lrn, String name) {
        forStudent(lrn);
        DOCS.add(new Document(nextId++, lrn, name, "", null, ""));
    }

    public static synchronized Optional<Document> find(int id) {
        return DOCS.stream().filter(d -> d.id() == id).findFirst();
    }

    /** Saves a pasted link on the card, replacing any earlier link on that card. */
    public static synchronized void saveLink(int id, String url) {
        for (int i = 0; i < DOCS.size(); i++) {
            Document d = DOCS.get(i);
            if (d.id() == id) DOCS.set(i, new Document(d.id(), d.lrn(), d.name(), d.fileName(), d.file(), url));
        }
    }

    /** Renames a card. */
    public static synchronized void rename(int id, String name) {
        for (int i = 0; i < DOCS.size(); i++) {
            Document d = DOCS.get(i);
            if (d.id() == id) DOCS.set(i, new Document(d.id(), d.lrn(), name, d.fileName(), d.file(), d.link()));
        }
    }

    /** Deletes a card, its link and its uploaded file. */
    public static synchronized void delete(int id) throws IOException {
        Optional<Document> d = find(id);
        DOCS.removeIf(x -> x.id() == id);
        if (d.isPresent() && d.get().file() != null) Files.deleteIfExists(d.get().file());
    }

    /** Saves the file and attaches it to the card, replacing any earlier file on that card. */
    public static synchronized void saveFile(int id, String originalName, byte[] data) throws IOException {
        Files.createDirectories(UPLOADS);
        String safe = originalName.replaceAll("[^A-Za-z0-9._-]", "_");
        Path file = UPLOADS.resolve(id + "_" + safe);
        Files.write(file, data);
        for (int i = 0; i < DOCS.size(); i++) {
            Document d = DOCS.get(i);
            if (d.id() == id) DOCS.set(i, new Document(d.id(), d.lrn(), d.name(), originalName, file, d.link()));
        }
    }
}
