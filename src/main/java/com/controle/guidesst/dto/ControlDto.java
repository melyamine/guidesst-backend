package com.controle.guidesst.dto;

import java.util.List;

public record ControlDto(
        Integer id,
        String category,
        String domaine,
        String question,
        String exigence,
        String risque,
        String mesureCorrective,
        String preventionTechnique,
        String noReferenceReason,
        List<LegalReferenceDto> legalReferences
) {
}