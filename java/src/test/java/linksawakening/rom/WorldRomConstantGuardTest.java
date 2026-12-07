package linksawakening.rom;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreeScanner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;

/** Guards every Java source under src/main against copied ROM locations. */
class WorldRomConstantGuardTest {
    // Genuine non-ROM constants only, keyed by filename and declaration name.
    // Empty after the full src/main audit; RomSymbols is generated separately.
    private static final Set<String> NON_ROM_ALLOW_LIST = Set.of();
    private static final Pattern LITERAL = Pattern.compile(
            "\\bint\\s+(\\w*(?:_BANK(?:_[AB])?|_ADDR(?:_[AB])?|_ADDRESS))\\s*=\\s*(?:0[xX][0-9a-fA-F]+|[0-9]+)\\b");

    @Test
    void inlineLiteralRomAddressesAreLimitedToExistingCallSites() throws IOException {
        Path baseline = Path.of("src/test/resources/rom/legacy-inline-rom-addresses.txt");
        var remaining = new ArrayList<>(Files.readAllLines(baseline).stream()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .toList());
        for (String address : inlineLiteralRomAddresses()) {
            assertTrue(remaining.remove(address), () -> address + ": use RomSymbols for inline ROM locations");
        }
        assertTrue(remaining.isEmpty(), () -> "Remove migrated inline ROM addresses from the baseline: " + remaining);
    }

    private static List<String> inlineLiteralRomAddresses() throws IOException {
        Path root = Path.of("src/main/java").toAbsolutePath();
        List<Path> sources;
        try (var paths = Files.walk(root)) {
            sources = paths.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !p.startsWith(root.resolve("linksawakening/rom")))
                    .sorted()
                    .toList();
        }
        var compiler = ToolProvider.getSystemJavaCompiler();
        var addresses = new ArrayList<String>();
        try (var files = compiler.getStandardFileManager(null, null, null)) {
            var parser = (JavacTask) compiler.getTask(
                    null, files, null, List.of("-proc:none"), null, files.getJavaFileObjectsFromPaths(sources));
            var numericLiteral = new TreeScanner<Boolean, Void>() {
                @Override
                public Boolean visitLiteral(LiteralTree literal, Void unused) {
                    return literal.getValue() instanceof Number;
                }

                @Override
                public Boolean reduce(Boolean first, Boolean second) {
                    return Boolean.TRUE.equals(first) || Boolean.TRUE.equals(second);
                }
            };
            var addressCalls = new TreeScanner<Void, String>() {
                @Override
                public Void visitNewClass(NewClassTree constructor, String file) {
                    String type = constructor.getIdentifier().toString();
                    if ((type.equals("RomAddress") || type.equals("linksawakening.rom.RomAddress"))
                            && Boolean.TRUE.equals(numericLiteral.scan(constructor.getArguments(), null))) {
                        String arguments = constructor.getArguments().stream()
                                .map(Object::toString)
                                .collect(Collectors.joining(", "));
                        addresses.add(file + " (" + arguments + ")");
                    }
                    return super.visitNewClass(constructor, file);
                }
            };
            for (var unit : parser.parse()) {
                String file = root.relativize(Path.of(unit.getSourceFile().toUri()))
                        .toString()
                        .replace('\\', '/');
                addressCalls.scan(unit, file);
            }
        }
        return addresses;
    }

    @Test
    void ownedPackagesDoNotIntroduceLiteralRomLocations() throws Exception {
        try (var paths = Files.walk(Path.of("src/main"))) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".java")
                            && !p.getFileName().toString().equals("RomSymbols.java"))
                    .toList()) {
                var matcher = LITERAL.matcher(Files.readString(path));
                while (matcher.find()) {
                    assertFalse(
                            !NON_ROM_ALLOW_LIST.contains(path.getFileName() + "." + matcher.group(1)),
                            path + ": use RomSymbols for " + matcher.group(1));
                }
            }
        }
    }

    @Test
    void sceneSpecificationsUseSymbols() throws Exception {
        try (var paths = Files.walk(Path.of("src/main"))) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                assertFalse(
                        Files.readString(path).matches("(?s).*new BackgroundSceneSpec\\(\\s*(?:0[xX]|[0-9]).*"),
                        path + ": scene ROM locations must use RomSymbols");
            }
        }
    }
}
