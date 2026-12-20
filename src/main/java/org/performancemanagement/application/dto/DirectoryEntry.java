package org.performancemanagement.application.dto;

import java.util.UUID;

public record DirectoryEntry(
        UUID id,
        String name,
        String email,
        UUID coachId
) {}
