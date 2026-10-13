package com.controle.guidesst.controller;



import com.controle.guidesst.dto.*;
import com.controle.guidesst.entity.ControlResultStatus;
import com.controle.guidesst.service.InspectionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/inspections")
public class InspectionController {

    private final InspectionService inspectionService;

    public InspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @PostMapping
    public InspectionDto create(@Valid @RequestBody InspectionCreateRequest request) {
        return inspectionService.create(request);
    }

    @GetMapping("/{id}")
    public InspectionDto get(@PathVariable Integer id) {
        return inspectionService.get(id);
    }

    @PostMapping("/{id}/complete")
    public InspectionDto complete(@PathVariable Integer id) {
        return inspectionService.complete(id);
    }

    // multipart/form-data : controlId, status, comment (optionnel), gravite (optionnel), photo (optionnel)
    @PostMapping(value = "/{id}/results", consumes = "multipart/form-data")
    public ControlResultDto addResult(
            @PathVariable Integer id,
            @RequestParam Integer controlId,
            @RequestParam ControlResultStatus status,
            @RequestParam(required = false) String comment,
            @RequestParam(required = false) String gravite,
            @RequestParam(required = false) MultipartFile photo) {
        return inspectionService.upsertResult(id, controlId, status, comment, gravite, photo);
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<String> handleNotFound(NoSuchElementException e) {
        return ResponseEntity.status(404).body(e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleBadRequest(IllegalArgumentException e) {
        return ResponseEntity.status(400).body(e.getMessage());
    }
}