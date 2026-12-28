package fr.suivicandidatures.mailbox;

import java.io.IOException;
import java.util.stream.Collectors;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import jakarta.mail.BodyPart;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;

/** Extrait le texte d'un e-mail, avec une ligne par bloc. Les pièces jointes ne sont pas téléchargées. */
final class MailText {

    private static final int MAX_PART_BYTES = 2_000_000;

    /** Séparateur que jsoup ne confond pas avec les retours à la ligne du code HTML. */
    private static final String LINE_BREAK = "\u2028";

    private MailText() {
    }

    static String of(Part message) throws MessagingException, IOException {
        // La version HTML d'abord : certains sites n'écrivent le nom de l'entreprise que là.
        String html = find(message, "text/html");
        if (html != null) {
            return fromHtml(html);
        }
        String plain = find(message, "text/plain");
        return plain == null ? "" : fromPlain(plain);
    }

    static String fromHtml(String html) {
        Document document = Jsoup.parse(html);
        document.select("head, script, style").remove();
        document.select("br, p, div, tr, td, li, table, h1, h2, h3, h4, h5, h6").forEach(block -> {
            block.before(LINE_BREAK);
            block.after(LINE_BREAK);
        });
        return tidy(document.text().replace(LINE_BREAK, "\n"));
    }

    /** Certains logiciels laissent des balises et des entités HTML dans la version texte. */
    static String fromPlain(String text) {
        return text.matches("(?s).*(</?(p|br|div)\\b|&[a-z]+;).*") ? fromHtml(text.replace("\n", "<br>")) : tidy(text);
    }

    private static String find(Part part, String type) throws MessagingException, IOException {
        if (Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())) {
            return null;
        }
        if (part.isMimeType(type)) {
            return part.getSize() <= MAX_PART_BYTES && part.getContent() instanceof String text ? text : null;
        }
        if (part.isMimeType("multipart/*") && part.getContent() instanceof Multipart multipart) {
            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart child = multipart.getBodyPart(i);
                String text = find(child, type);
                if (text != null) {
                    return text;
                }
            }
        }
        return null;
    }

    /** Retire les lignes vides et les espaces invisibles que les newsletters ajoutent. */
    private static String tidy(String text) {
        return text.replaceAll("[\\u200B-\\u200F\\u2060\\uFEFF\\u00AD\\u034F]", "")
                .lines()
                .map(line -> line.replaceAll("[\\s\\u00A0\\u202F\\u2007]+", " ").strip())
                .filter(line -> !line.isEmpty())
                .collect(Collectors.joining("\n"));
    }
}
