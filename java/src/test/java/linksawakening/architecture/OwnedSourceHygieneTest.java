package linksawakening.architecture;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Protects source hygiene without file-size limits or exceptions for large cohesive classes. */
class OwnedSourceHygieneTest {
    private static final Path MAIN = Path.of("src/main/java/linksawakening");

    @Test
    void ownedMainAndTestSourcesUseExplicitImports() throws Exception {
        Pattern wildcard = Pattern.compile("(?m)^import\\s+(?:static\\s+)?[^;]+\\.\\*;");
        for (String sourceSet : new String[] {"main", "test"}) {
            try (var files = Files.walk(Path.of("src", sourceSet, "java", "linksawakening"))) {
                for (Path file :
                        files.filter(p -> p.toString().endsWith(".java")).toList()) {
                    assertFalse(wildcard.matcher(Files.readString(file)).find(), file.toString());
                }
            }
        }
    }

    @Test
    void runtimeDoesNotExposeInspectionHooksForTests() throws Exception {
        Pattern hook = Pattern.compile("\\b\\w*ForTest\\w*\\s*\\(");
        try (var files = Files.walk(MAIN)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                assertFalse(hook.matcher(Files.readString(file)).find(), file.toString());
            }
        }
    }

    @Test
    void onlyCliUsageAndDebugLogMayWriteDirectlyToTheConsole() throws Exception {
        Pattern console = Pattern.compile("\\bSystem\\s*\\.\\s*(?:out|err)\\b|\\bprintStackTrace\\b");
        try (var files = Files.walk(MAIN)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                if (file.equals(MAIN.resolve("diagnostics/DebugLog.java"))) continue;
                String source = Files.readString(file);
                if (file.equals(MAIN.resolve("app/GameSession.java"))) {
                    // The command-line help response is user-facing output.
                    source = source.replaceFirst(Pattern.quote("System.out.print(LaunchOptions.usage());"), "");
                }
                assertFalse(console.matcher(source).find(), file + ": route diagnostics through DebugLog");
            }
        }
    }
}
