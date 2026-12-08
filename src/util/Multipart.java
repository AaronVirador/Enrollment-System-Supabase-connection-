package util;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads a multipart/form-data request body: its text fields and its uploaded files. */
public final class Multipart {

    /** One uploaded file: the name it had on the sender's computer, and its bytes. */
    public record FilePart(String filename, byte[] data) {}

    public final Map<String, String> fields = new HashMap<>();
    public final Map<String, FilePart> files = new HashMap<>();

    private Multipart() {}

    public static Multipart parse(String contentType, byte[] body) {
        Multipart form = new Multipart();
        String boundary = null;
        if (contentType != null) {
            for (String part : contentType.split(";")) {
                String t = part.trim();
                if (t.startsWith("boundary=")) boundary = t.substring("boundary=".length()).replace("\"", "");
            }
        }
        if (boundary == null) return form;

        byte[] delimiter = ("--" + boundary).getBytes(StandardCharsets.ISO_8859_1);
        byte[] crlf = "\r\n".getBytes(StandardCharsets.ISO_8859_1);
        byte[] blankLine = "\r\n\r\n".getBytes(StandardCharsets.ISO_8859_1);

        int start = indexOf(body, delimiter, 0);
        while (start >= 0) {
            int partStart = start + delimiter.length;
            int next = indexOf(body, delimiter, partStart);
            if (next < 0) break;
            int partEnd = next - crlf.length; // the CRLF before the next delimiter is not data
            int headersStart = startsWith(body, crlf, partStart) ? partStart + crlf.length : partStart;
            int headerEnd = indexOf(body, blankLine, headersStart);
            if (headerEnd >= 0 && headerEnd <= partEnd) {
                String headers = new String(body, headersStart, headerEnd - headersStart, StandardCharsets.UTF_8);
                int dataStart = headerEnd + blankLine.length;
                byte[] data = Arrays.copyOfRange(body, dataStart, Math.max(dataStart, partEnd));
                String name = attribute(headers, "name");
                String filename = attribute(headers, "filename");
                if (name != null && filename != null) form.files.put(name, new FilePart(filename, data));
                else if (name != null) form.fields.put(name, new String(data, StandardCharsets.UTF_8));
            }
            start = next;
        }
        return form;
    }

    private static String attribute(String headers, String key) {
        Matcher m = Pattern.compile("\\b" + key + "=\"([^\"]*)\"").matcher(headers);
        return m.find() ? m.group(1) : null;
    }

    private static boolean startsWith(byte[] body, byte[] prefix, int at) {
        if (at < 0 || at + prefix.length > body.length) return false;
        return Arrays.equals(body, at, at + prefix.length, prefix, 0, prefix.length);
    }

    private static int indexOf(byte[] body, byte[] needle, int from) {
        for (int i = from; i + needle.length <= body.length; i++) {
            if (startsWith(body, needle, i)) return i;
        }
        return -1;
    }
}
