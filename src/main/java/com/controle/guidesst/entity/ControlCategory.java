package com.controle.guidesst.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "control_categories")
public class ControlCategory {

    @Id
    private Integer id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    public ControlCategory() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}