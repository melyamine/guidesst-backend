package com.controle.guidesst.controller;


import com.controle.guidesst.dto.ControlDto;
import com.controle.guidesst.service.ControlService;
import org.springframework.web.bind.annotation.*;

        import java.util.List;

@RestController
@RequestMapping("/api/controls")
public class ControlController {

    private final ControlService controlService;

    public ControlController(ControlService controlService) {
        this.controlService = controlService;
    }

    @GetMapping
    public List<ControlDto> getAll(@RequestParam(required = false) Integer categoryId) {
        if (categoryId != null) {
            return controlService.getByCategory(categoryId);
        }
        return controlService.getAll();
    }
}