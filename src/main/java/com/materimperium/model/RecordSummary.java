package com.materimperium.model;

import jakarta.persistence.*;

@Entity
@Table(name = "record_summary",
       uniqueConstraints = @UniqueConstraint(columnNames = {"file_upload_id", "record_code"}))
public class RecordSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "file_upload_id", nullable = false, length = 36)
    private String fileUploadId;

    @Column(name = "record_code", nullable = false)
    private String recordCode;

    @Column(name = "total", nullable = false)
    private Long total;

    public RecordSummary() {
    }

    public RecordSummary(String fileUploadId, String recordCode, Long total) {
        this.fileUploadId = fileUploadId;
        this.recordCode = recordCode;
        this.total = total;
    }


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFileUploadId() {
        return fileUploadId;
    }

    public void setFileUploadId(String fileUploadId) {
        this.fileUploadId = fileUploadId;
    }

    public String getRecordCode() {
        return recordCode;
    }

    public void setRecordCode(String recordCode) {
        this.recordCode = recordCode;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }
}
