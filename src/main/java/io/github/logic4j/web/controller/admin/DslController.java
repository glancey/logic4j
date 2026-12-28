package io.github.logic4j.web.controller.admin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Stores and retrieves user-authored DSLs (reading B) as JSON files under
 * {@value #DIR_NAME} in the working directory. A DSL is the value built on the
 * client (sorts, operator signatures, record types and certified rule ASTs); the
 * server keeps it verbatim — references are by name, so the JSON round-trips.
 */
@RestController
public class DslController {

    private static final String DIR_NAME = "dsls";
    private static final Path DIR = Path.of(DIR_NAME);
    // a safe file stem: letters, digits, dash, underscore — no path separators
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]+");

    @PostMapping(value = "/api/dsl/{name}",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> save(@PathVariable("name") String name, @RequestBody String dslJson)
            throws IOException {
        if (!NAME.matcher(name).matches()) {
            return ResponseEntity.badRequest().body("{\"error\":\"invalid name\"}");
        }
        Files.createDirectories(DIR);
        Files.writeString(DIR.resolve(name + ".json"), dslJson, StandardCharsets.UTF_8);
        return ResponseEntity.ok("{\"saved\":\"" + name + "\"}");
    }

    @GetMapping(value = "/api/dsl/{name}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> load(@PathVariable("name") String name) throws IOException {
        if (!NAME.matcher(name).matches()) {
            return ResponseEntity.badRequest().build();
        }
        Path file = DIR.resolve(name + ".json");
        if (!Files.exists(file)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Files.readString(file, StandardCharsets.UTF_8));
    }

    @GetMapping(value = "/api/dsl", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<String> list() throws IOException {
        if (!Files.isDirectory(DIR)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(DIR)) {
            return files.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - ".json".length()))
                    .sorted()
                    .toList();
        }
    }
}
