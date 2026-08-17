package com.saathi.analytics.dto;

public class InsightItemDto {

    private String id;
    private String type; // IMPROVEMENT, HIGHLIGHT, STREAK, GOAL, SCHEDULE
    private String title;
    private String description;
    private String icon;

    public InsightItemDto() {
    }

    public InsightItemDto(String id, String type, String title, String description, String icon) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.description = description;
        this.icon = icon;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }
}
