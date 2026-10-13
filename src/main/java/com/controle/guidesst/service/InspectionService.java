package com.controle.guidesst.service;



import com.controle.guidesst.dto.*;
import com.controle.guidesst.entity.*;
import com.controle.guidesst.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class InspectionService {

    private final InspectionRepository inspectionRepository;
    private final UsineRepository usineRepository;
    private final ZoneRepository zoneRepository;
    private final ControlRepository controlRepository;
    private final ControlResultRepository controlResultRepository;
    private final FileStorageService fileStorageService;

    public InspectionService(InspectionRepository inspectionRepository,
                             UsineRepository usineRepository,
                             ZoneRepository zoneRepository,
                             ControlRepository controlRepository,
                             ControlResultRepository controlResultRepository,
                             FileStorageService fileStorageService) {
        this.inspectionRepository = inspectionRepository;
        this.usineRepository = usineRepository;
        this.zoneRepository = zoneRepository;
        this.controlRepository = controlRepository;
        this.controlResultRepository = controlResultRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public InspectionDto create(InspectionCreateRequest request) {
        Usine usine = usineRepository.findById(request.usineId())
                .orElseThrow(() -> new NoSuchElementException("Usine introuvable : " + request.usineId()));
        Zone zone = zoneRepository.findById(request.zoneId())
                .orElseThrow(() -> new NoSuchElementException("Zone introuvable : " + request.zoneId()));

        if (!zone.getUsine().getId().equals(usine.getId())) {
            throw new IllegalArgumentException("Cette zone n'appartient pas à l'usine sélectionnée.");
        }

        Inspection inspection = new Inspection();
        inspection.setUsine(usine);
        inspection.setZone(zone);
        inspection.setInspecteur(request.inspecteur());

        return toDto(inspectionRepository.save(inspection));
    }

    @Transactional(readOnly = true)
    public InspectionDto get(Integer id) {
        return inspectionRepository.findById(id)
                .map(this::toDto)
                .orElseThrow(() -> new NoSuchElementException("Inspection introuvable : " + id));
    }

    @Transactional
    public InspectionDto complete(Integer id) {
        Inspection inspection = inspectionRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Inspection introuvable : " + id));
        inspection.setStatus(InspectionStatus.TERMINEE);
        inspection.setCompletedAt(OffsetDateTime.now());
        return toDto(inspection);
    }

    @Transactional
    public ControlResultDto upsertResult(Integer inspectionId, Integer controlId,
                                         ControlResultStatus status, String comment,
                                         String gravite, MultipartFile photo) {
        Inspection inspection = inspectionRepository.findById(inspectionId)
                .orElseThrow(() -> new NoSuchElementException("Inspection introuvable : " + inspectionId));
        Control control = controlRepository.findById(controlId)
                .orElseThrow(() -> new NoSuchElementException("Contrôle introuvable : " + controlId));

        ControlResult result = controlResultRepository
                .findByInspectionIdAndControlId(inspectionId, controlId)
                .orElseGet(() -> {
                    ControlResult r = new ControlResult();
                    r.setInspection(inspection);
                    r.setControl(control);
                    return r;
                });

        result.setStatus(status);
        result.setComment(comment);
        result.setGravite(gravite);

        if (photo != null && !photo.isEmpty()) {
            result.setPhotoPath(fileStorageService.save(photo));
        }

        ControlResult saved = controlResultRepository.save(result);
        return toResultDto(saved);
    }

    private InspectionDto toDto(Inspection i) {
        List<ControlResultDto> results = i.getResults().stream()
                .map(this::toResultDto)
                .toList();

        return new InspectionDto(
                i.getId(),
                i.getUsine().getName(),
                i.getZone().getName(),
                i.getInspecteur(),
                i.getStatus().name(),
                i.getStartedAt(),
                i.getCompletedAt(),
                results
        );
    }

    private ControlResultDto toResultDto(ControlResult r) {
        return new ControlResultDto(
                r.getId(),
                r.getControl().getId(),
                r.getControl().getDomaine(),
                r.getControl().getQuestion(),
                r.getStatus().name(),
                r.getComment(),
                r.getPhotoPath(),
                r.getGravite()
        );
    }
}
