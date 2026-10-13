package com.controle.guidesst.controller;




import com.controle.guidesst.dto.ControlCategoryDto;
import com.controle.guidesst.repository.ControlCategoryRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/control-categories")
public class ControlCategoryController {

    private final ControlCategoryRepository repository;

    public ControlCategoryController(ControlCategoryRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<ControlCategoryDto> getAll() {
        return repository.findAll().stream()
                .map(c -> new ControlCategoryDto(c.getId(), c.getName()))
                .toList();
    }
}