package com.pawcare.records;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "practice_records")
public class PracticeRecord {
    @Id
    private UUID id;

    @Column(nullable = false, length = 32)
    private String category;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, length = 500)
    private String detail;

    @Column(nullable = false, length = 80)
    private String status;

    @Column(nullable = false, length = 100)
    private String meta;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PracticeRecord() {
    }

    public PracticeRecord(String category, String name, String detail, String status, String meta) {
        this.id = UUID.randomUUID();
        this.category = category;
        this.name = name;
        this.detail = detail;
        this.status = status;
        this.meta = meta;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getCategory() {
        return category;
    }

    public String getName() {
        return name;
    }

    public String getDetail() {
        return detail;
    }

    public String getStatus() {
        return status;
    }

    public String getMeta() {
        return meta;
    }
}
