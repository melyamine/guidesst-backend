package com.controle.guidesst.repository;


import com.controle.guidesst.entity.Zone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ZoneRepository extends JpaRepository<Zone, Integer> {

    List<Zone> findByUsineId(Integer usineId);
}