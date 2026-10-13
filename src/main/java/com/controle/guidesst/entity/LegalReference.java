package com.controle.guidesst.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "legal_references")
public class LegalReference {

    @Id
    private Integer id;

    @Column(name = "ref_type", nullable = false, length = 30)
    private String refType;

    @Column(name = "ref_label", nullable = false, unique = true, length = 150)
    private String refLabel;

    @Column(name = "ref_number", length = 50)
    private String refNumber;

    public LegalReference() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getRefType() {
        return refType;
    }

    public void setRefType(String refType) {
        this.refType = refType;
    }

    public String getRefLabel() {
        return refLabel;
    }

    public void setRefLabel(String refLabel) {
        this.refLabel = refLabel;
    }

    public String getRefNumber() {
        return refNumber;
    }

    public void setRefNumber(String refNumber) {
        this.refNumber = refNumber;
    }
}