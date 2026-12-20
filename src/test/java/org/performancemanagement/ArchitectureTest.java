package org.performancemanagement;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchitectureTest {
    @Test
    void domainAllowsJpaButKeepsSpringAndInfrastructureOut() throws IOException {
        checkImports("domain", "java.", "org.performancemanagement.domain.", "jakarta.persistence.");
    }

    @Test
    void applicationUsesPortsAndTransactionAnnotations() throws IOException {
        checkImports("application", "java.", "org.performancemanagement.application.", "org.performancemanagement.domain.",
                "org.springframework.stereotype.Service", "org.springframework.transaction.annotation.");
    }

    @Test
    void repositoryContractsDoNotDependOnSpringData() throws IOException {
        checkImports("application/port", "java.", "org.performancemanagement.domain.", "org.performancemanagement.application.port.");
    }

    @Test
    void persistenceHasNoControllersOrServiceImports() throws IOException {
        checkImports("infrastructure/persistence", "java.", "org.performancemanagement.domain.",
                "org.performancemanagement.application.port.", "org.springframework.data.");
    }

    private void checkImports(String layer, String... allowed) throws IOException {
        try (var files = Files.walk(Path.of("src/main/java/org/performancemanagement", layer))) {
            for (var file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                for (String line : Files.readAllLines(file)) {
                    String statement = line.strip();
                    if (statement.startsWith("import ")) {
                        String name = statement.substring(7).replaceFirst("^static ", "");
                        assertTrue(java.util.Arrays.stream(allowed).anyMatch(name::startsWith),
                                file + " has an unexpected import: " + name);
                    }
                }
            }
        }
    }
}
