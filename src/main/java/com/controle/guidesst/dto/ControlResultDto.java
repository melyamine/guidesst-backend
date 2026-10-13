package com.controle.guidesst.dto;



public record ControlResultDto(
        Integer id,
        Integer controlId,
        String domaine,
        String question,
        String status,
        String comment,
        String photoPath,
        String gravite
) {
}
