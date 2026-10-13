package com.controle.guidesst.repository;

import com.controle.guidesst.entity.ControlResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ControlResultRepository extends JpaRepository<ControlResult, Integer> {

    Optional<ControlResult> findByInspectionIdAndControlId(Integer inspectionId, Integer controlId);
}