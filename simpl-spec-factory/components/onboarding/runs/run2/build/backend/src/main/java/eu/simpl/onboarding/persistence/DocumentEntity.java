package eu.simpl.onboarding.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

/** Persistence of Document (see docs/architecture.md for the CDM trace). */
@Entity
@Table(name = "onboarding_document")
public class DocumentEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "request_id")
    private UUID requestId;

    @Column(name = "position")
    private int position;

    @Column(name = "document_template_id")
    private UUID documentTemplateId;

    @Column(name = "dt_name")
    private String dtName;

    @Column(name = "dt_description")
    private String dtDescription;

    @Column(name = "dt_created_at")
    private Instant dtCreatedAt;

    @Column(name = "dt_updated_at")
    private Instant dtUpdatedAt;

    @Column(name = "description")
    private String description;

    @Column(name = "mime_type_id")
    private UUID mimeTypeId;

    @Column(name = "mandatory")
    private boolean mandatory;

    @Column(name = "type")
    private String type;

    @Column(name = "requested_by_notary")
    private boolean requestedByNotary;

    @Column(name = "filename")
    private String filename;

    @Column(name = "filesize")
    private Long filesize;

    @Column(name = "eidas_verified")
    private Boolean eidasVerified;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;


    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public void setRequestId(UUID requestId) {
        this.requestId = requestId;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public UUID getDocumentTemplateId() {
        return documentTemplateId;
    }

    public void setDocumentTemplateId(UUID documentTemplateId) {
        this.documentTemplateId = documentTemplateId;
    }

    public String getDtName() {
        return dtName;
    }

    public void setDtName(String dtName) {
        this.dtName = dtName;
    }

    public String getDtDescription() {
        return dtDescription;
    }

    public void setDtDescription(String dtDescription) {
        this.dtDescription = dtDescription;
    }

    public Instant getDtCreatedAt() {
        return dtCreatedAt;
    }

    public void setDtCreatedAt(Instant dtCreatedAt) {
        this.dtCreatedAt = dtCreatedAt;
    }

    public Instant getDtUpdatedAt() {
        return dtUpdatedAt;
    }

    public void setDtUpdatedAt(Instant dtUpdatedAt) {
        this.dtUpdatedAt = dtUpdatedAt;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public UUID getMimeTypeId() {
        return mimeTypeId;
    }

    public void setMimeTypeId(UUID mimeTypeId) {
        this.mimeTypeId = mimeTypeId;
    }

    public boolean getMandatory() {
        return mandatory;
    }

    public void setMandatory(boolean mandatory) {
        this.mandatory = mandatory;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public boolean getRequestedByNotary() {
        return requestedByNotary;
    }

    public void setRequestedByNotary(boolean requestedByNotary) {
        this.requestedByNotary = requestedByNotary;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public Long getFilesize() {
        return filesize;
    }

    public void setFilesize(Long filesize) {
        this.filesize = filesize;
    }

    public Boolean getEidasVerified() {
        return eidasVerified;
    }

    public void setEidasVerified(Boolean eidasVerified) {
        this.eidasVerified = eidasVerified;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
