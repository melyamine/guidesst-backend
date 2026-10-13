package com.controle.guidesst.service;

import com.controle.guidesst.dto.ControlDto;
import com.controle.guidesst.dto.LegalReferenceDto;
import com.controle.guidesst.entity.Control;
import com.controle.guidesst.entity.ControlLegalReference;
import com.controle.guidesst.repository.ControlRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ControlService {

    private final ControlRepository controlRepository;

    public ControlService(ControlRepository controlRepository) {
        this.controlRepository = controlRepository;
    }

    @Transactional(readOnly = true)
    public List<ControlDto> getAll() {
        return controlRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ControlDto> getByCategory(Integer categoryId) {
        return controlRepository.findByCategoryId(categoryId).stream()
                .map(this::toDto)
                .toList();
    }

    private ControlDto toDto(Control c) {
        List<LegalReferenceDto> refs = c.getLegalReferences().stream()
                .map(this::toLegalReferenceDto)
                .toList();

        return new ControlDto(
                c.getId(),
                c.getCategory().getName(),
                c.getDomaine(),
                c.getQuestion(),
                c.getExigence(),
                c.getRisque(),
                c.getMesureCorrective(),
                c.getPreventionTechnique(),
                c.getNoReferenceReason(),
                refs
        );
    }

    private LegalReferenceDto toLegalReferenceDto(ControlLegalReference clr) {
        return new LegalReferenceDto(
                clr.getLegalReference().getRefType(),
                clr.getLegalReference().getRefLabel(),
                clr.getLegalReference().getRefNumber(),
                clr.getArticle()
        );
    }
}