package com.controle.guidesst.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "controls")
public class Control {

    @Id
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private ControlCategory category;

    @Column(nullable = false, length = 150)
    private String domaine;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String question;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String exigence;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String risque;

    @Column(name = "mesure_corrective", nullable = false, columnDefinition = "TEXT")
    private String mesureCorrective;

    @Column(name = "prevention_technique", nullable = false, columnDefinition = "TEXT")
    private String preventionTechnique;

    @Column(name = "no_reference_reason", columnDefinition = "TEXT")
    private String noReferenceReason;

    @Column(name = "source_document", nullable = false, length = 120)
    private String sourceDocument = "GUIDE_SST_ANAS";

    @OneToMany(mappedBy = "control", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ControlLegalReference> legalReferences = new ArrayList<>();

    public Control() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public ControlCategory getCategory() {
        return category;
    }

    public void setCategory(ControlCategory category) {
        this.category = category;
    }

    public String getDomaine() {
        return domaine;
    }

    public void setDomaine(String domaine) {
        this.domaine = domaine;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getExigence() {
        return exigence;
    }

    public void setExigence(String exigence) {
        this.exigence = exigence;
    }

    public String getRisque() {
        return risque;
    }

    public void setRisque(String risque) {
        this.risque = risque;
    }

    public String getMesureCorrective() {
        return mesureCorrective;
    }

    public void setMesureCorrective(String mesureCorrective) {
        this.mesureCorrective = mesureCorrective;
    }

    public String getPreventionTechnique() {
        return preventionTechnique;
    }

    public void setPreventionTechnique(String preventionTechnique) {
        this.preventionTechnique = preventionTechnique;
    }

    public String getNoReferenceReason() {
        return noReferenceReason;
    }

    public void setNoReferenceReason(String noReferenceReason) {
        this.noReferenceReason = noReferenceReason;
    }

    public String getSourceDocument() {
        return sourceDocument;
    }

    public void setSourceDocument(String sourceDocument) {
        this.sourceDocument = sourceDocument;
    }

    public List<ControlLegalReference> getLegalReferences() {
        return legalReferences;
    }

    public void setLegalReferences(List<ControlLegalReference> legalReferences) {
        this.legalReferences = legalReferences;
    }
}