package fr.suivicandidatures.common;

import java.text.Normalizer;
import java.util.Locale;

/** Rend deux textes comparables malgré la casse, les accents et la ponctuation. */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String withoutAccents(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    /** Garde + et # pour distinguer C, C++ et C#. */
    public static String simplify(String text) {
        return withoutAccents(text)
                .replaceAll("[^a-z0-9+#]+", " ")
                .trim();
    }

    /** « Exemple Tech », « EXEMPLE-TECH » et « Exemple Tech SAS » désignent la même entreprise. */
    public static String companyKey(String company) {
        String simple = simplify(company);
        String withoutLegalForm = simple.replaceAll("\\b(sas|sasu|sa|sarl|eurl|gmbh|ltd|inc)\\b", "").replace(" ", "");
        return withoutLegalForm.isEmpty() ? simple : withoutLegalForm;
    }
}
