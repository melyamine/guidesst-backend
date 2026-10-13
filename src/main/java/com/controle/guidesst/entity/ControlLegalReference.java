package com.controle.guidesst.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "control_legal_references")
@IdClass(ControlLegalReference.ControlLegalReferenceId.class)
public class ControlLegalReference {

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "control_id", nullable = false)
    private Control control;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "legal_reference_id", nullable = false)
    private LegalReference legalReference;

    @Column(length = 300)
    private String article;

    public ControlLegalReference() {
    }

    public Control getControl() {
        return control;
    }

    public void setControl(Control control) {
        this.control = control;
    }

    public LegalReference getLegalReference() {
        return legalReference;
    }

    public void setLegalReference(LegalReference legalReference) {
        this.legalReference = legalReference;
    }

    public String getArticle() {
        return article;
    }

    public void setArticle(String article) {
        this.article = article;
    }

    // Classe d'ID composite, requise par @IdClass.
    // Doit implémenter Serializable, equals() et hashCode().
    public static class ControlLegalReferenceId implements Serializable {
        private Integer control;
        private Integer legalReference;

        public ControlLegalReferenceId() {
        }

        public ControlLegalReferenceId(Integer control, Integer legalReference) {
            this.control = control;
            this.legalReference = legalReference;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ControlLegalReferenceId)) return false;
            ControlLegalReferenceId that = (ControlLegalReferenceId) o;
            return Objects.equals(control, that.control)
                    && Objects.equals(legalReference, that.legalReference);
        }

        @Override
        public int hashCode() {
            return Objects.hash(control, legalReference);
        }
    }
}