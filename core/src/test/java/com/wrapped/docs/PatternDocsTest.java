package com.wrapped.docs;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The presenters' walkthroughs: one per design pattern, and every class they point at really exists. */
class PatternDocsTest {
    private static final Path ROOT = Path.of(System.getProperty("wrapped.assets")).toAbsolutePath().getParent();
    private static final String[] PATTERNS = {"singleton", "state", "strategy", "template-method", "observer", "composite",
            "decorator", "abstract-factory", "memento"};
    private static final Pattern SOURCE = Pattern.compile("core/src/main/java/[\\w/]+\\.java");

    @Test
    void everyPatternHasAWalkthroughAndTheIndexListsIt() throws IOException {
        Path index = ROOT.resolve("docs/patterns/README.md");
        assertTrue(Files.isRegularFile(index), "the index of walkthroughs");
        String listed = Files.readString(index);
        for (String pattern : PATTERNS) {
            assertTrue(Files.isRegularFile(ROOT.resolve("docs/patterns/" + pattern + ".md")), "a walkthrough of " + pattern);
            assertTrue(listed.contains(pattern + ".md"), "the index links " + pattern);
        }
    }

    @Test
    void everySourceFileAWalkthroughCitesExists() throws IOException {
        for (String pattern : PATTERNS) {
            Path doc = ROOT.resolve("docs/patterns/" + pattern + ".md");
            if (!Files.isRegularFile(doc)) continue;
            Matcher cited = SOURCE.matcher(Files.readString(doc));
            int count = 0;
            while (cited.find()) {
                count++;
                assertTrue(Files.isRegularFile(ROOT.resolve(cited.group())), pattern + ".md cites a missing file: " + cited.group());
            }
            assertTrue(count >= 2, pattern + ".md points at the code it describes");
        }
    }
}
