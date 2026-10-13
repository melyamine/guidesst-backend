package com.controle.guidesst.dto;

public record LegalReferenceDto(
        String refType,
        String refLabel,
        String refNumber,
        String article
) {
}