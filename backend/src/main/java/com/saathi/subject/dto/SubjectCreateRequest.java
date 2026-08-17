package com.saathi.subject.dto;

import com.saathi.common.enums.SubjectCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class SubjectCreateRequest {

    @NotBlank(message = "Subject name is required")
    @Size(max = 100, message = "Subject name must not exceed 100 characters")
    private String name;

    @Size(max = 20, message = "Subject code must not exceed 20 characters")
    private String code;

    @Pattern(regexp = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$", message = "Color code must be a valid hex color (e.g. #4F46E5)")
    private String colorCode = "#4F46E5";

    @NotNull(message = "Category is required")
    private SubjectCategory category = SubjectCategory.ACADEMIC;

    public SubjectCreateRequest() {
    }

    public SubjectCreateRequest(String name, String code, String colorCode, SubjectCategory category) {
        this.name = name;
        this.code = code;
        this.colorCode = colorCode != null ? colorCode : "#4F46E5";
        this.category = category != null ? category : SubjectCategory.ACADEMIC;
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
}
