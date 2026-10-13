package com.controle.guidesst.repository;

import com.controle.guidesst.entity.Control;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ControlRepository extends JpaRepository<Control, Integer> {

    List<Control> findByCategoryId(Integer categoryId);
}