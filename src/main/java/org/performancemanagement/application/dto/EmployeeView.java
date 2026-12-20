package org.performancemanagement.application.dto;

import java.util.UUID;

public record EmployeeView(
        UUID id,
        String name
) {}
