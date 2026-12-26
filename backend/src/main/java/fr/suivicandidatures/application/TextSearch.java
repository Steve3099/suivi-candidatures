package fr.suivicandidatures.application;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.suivicandidatures.common.TextNormalizer;

/**
 * Recherche dans l'entreprise, le poste, le lieu et l'origine. Tous les mots doivent être trouvés,
 * dans n'importe quel ordre et n'importe quel champ : « java nice » trouve un poste Java à Nice.
 */
final class TextSearch {

    private final List<String> words;

    TextSearch(String query) {
        this.words = Arrays.stream(prepare(query).split(" ")).filter(word -> !word.isEmpty()).toList();
    }

    boolean matches(JobApplication application) {
        String source = application.getSource() == null ? null : application.getSource().getLabel();
        String text = Stream.of(application.getCompany(), application.getPosition(), application.getLocation(), source)
                .filter(Objects::nonNull)
                .map(TextSearch::prepare)
                .collect(Collectors.joining(" "));
        return words.stream().allMatch(text::contains);
    }

    /** « Full-stack », « full stack » et « fullstack » s'écrivent de la même façon. */
    private static String prepare(String text) {
        return TextNormalizer.simplify(text).replaceAll("\\b(full|front|back) (stack|end)\\b", "$1$2");
    }
}
