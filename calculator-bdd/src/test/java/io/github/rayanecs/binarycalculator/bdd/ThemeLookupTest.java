package io.github.rayanecs.binarycalculator.bdd;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ThemeLookupTest {
    private static final String STYLESHEET_PATH =
            "/io/github/rayanecs/binarycalculator/ui/view/";
    private static final Pattern DECLARATION_VALUE = Pattern.compile(":\\s*([^;{}]+);");
    private static final Pattern LOOKUP = Pattern.compile("(?<![\\w-])-fx-[a-z][a-z0-9-]*");
    private static final Pattern ROOT_RULE = Pattern.compile("(?s)(?:^|})\\s*\\.root\\s*\\{([^}]*)}");
    private static final Pattern DEFINITION = Pattern.compile("(-fx-[a-z][a-z0-9-]*)\\s*:");

    @Test
    void everyUsedColorLookupIsDefinedOnTheSceneRootInBothThemes() throws IOException {
        Set<String> lookups = new HashSet<>();
        for (String stylesheet : List.of("calculator.css", "circuit.css")) {
            Matcher declarations = DECLARATION_VALUE.matcher(readStylesheet(stylesheet));
            while (declarations.find()) {
                Matcher lookup = LOOKUP.matcher(declarations.group(1));
                while (lookup.find()) {
                    lookups.add(lookup.group());
                }
            }
        }
        assertFalse(lookups.isEmpty(), "Expected color lookups in the view stylesheets");

        for (String theme : List.of("light.css", "dark.css")) {
            Matcher rootRule = ROOT_RULE.matcher(readStylesheet(theme));
            assertTrue(rootRule.find(), theme + " must define colors on the Scene's .root");

            Set<String> definitions = new HashSet<>();
            Matcher definition = DEFINITION.matcher(rootRule.group(1));
            while (definition.find()) {
                definitions.add(definition.group(1));
            }
            List<String> missing = new ArrayList<>(lookups);
            missing.removeAll(definitions);
            assertTrue(missing.isEmpty(), theme + " is missing lookups: " + missing);
        }
    }

    private String readStylesheet(String name) throws IOException {
        try (InputStream stream = getClass().getResourceAsStream(STYLESHEET_PATH + name)) {
            assertTrue(stream != null, "Missing stylesheet resource: " + name);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
