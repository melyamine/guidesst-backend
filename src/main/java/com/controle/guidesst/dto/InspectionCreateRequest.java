package com.controle.guidesst.dto;

import jakarta.validation.constraints.NotNull;

public record InspectionCreateRequest(
        @NotNull Integer usineId,
        @NotNull Integer zoneId,
        String inspecteur
) {
}