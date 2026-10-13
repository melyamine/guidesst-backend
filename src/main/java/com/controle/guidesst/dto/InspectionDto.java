package com.controle.guidesst.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record InspectionDto(
        Integer id,
        String usineName,
        String zoneName,
        String inspecteur,
        String status,
        OffsetDateTime startedAt,
        OffsetDateTime completedAt,
        List<ControlResultDto> results
) {
}
