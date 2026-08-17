package com.saathi.subject.dto;

import com.saathi.common.enums.SubjectCategory;
import com.saathi.subject.entity.Subject;

import java.time.Instant;
import java.util.UUID;

public class SubjectDto {

    private UUID id;
    private String name;
    private String code;
    private String colorCode;
    private SubjectCategory category;
    private boolean isCustom;
    private Instant createdAt;

    public SubjectDto() {
    }

    public static SubjectDto fromEntity(Subject subject) {
        if (subject == null) return null;
        SubjectDto dto = new SubjectDto();
        dto.setId(subject.getId());
        dto.setName(subject.getName());
        dto.setCode(subject.getCode());
        dto.setColorCode(subject.getColorCode());
        dto.setCategory(subject.getCategory());
        dto.setCustom(subject.isCustom());
        dto.setCreatedAt(subject.getCreatedAt());
        return dto;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getColorCode() {
        return colorCode;
    }

    public void setColorCode(String colorCode) {
        this.colorCode = colorCode;
    }

    public SubjectCategory getCategory() {
        return category;
    }

    public void setCategory(SubjectCategory category) {
        this.category = category;
    }

    public boolean isCustom() {
        return isCustom;
    }

    public void setCustom(boolean custom) {
        isCustom = custom;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
