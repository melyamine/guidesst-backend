package com.controle.guidesst.controller;



import com.controle.guidesst.dto.UsineDto;
import com.controle.guidesst.dto.ZoneDto;
import com.controle.guidesst.repository.UsineRepository;
import com.controle.guidesst.repository.ZoneRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usines")
public class UsineController {

    private final UsineRepository usineRepository;
    private final ZoneRepository zoneRepository;

    public UsineController(UsineRepository usineRepository, ZoneRepository zoneRepository) {
        this.usineRepository = usineRepository;
        this.zoneRepository = zoneRepository;
    }

    @GetMapping
    public List<UsineDto> getAll() {
        return usineRepository.findAll().stream()
                .map(u -> new UsineDto(u.getId(), u.getName(), u.getAddress()))
                .toList();
    }

    @GetMapping("/{usineId}/zones")
    public List<ZoneDto> getZones(@PathVariable Integer usineId) {
        return zoneRepository.findByUsineId(usineId).stream()
                .map(z -> new ZoneDto(z.getId(), z.getName()))
                .toList();
    }
}