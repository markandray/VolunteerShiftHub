package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import tools.jackson.databind.annotation.JsonDeserialize;

import java.util.List;

public class VolunteerShiftReplaceRequest {

    @NotBlank
    @Size(min = 2, max = 100)
    @JsonDeserialize(using = StrictStringDeserializer.class)
    private String title;

    @NotBlank
    @Size(min = 5, max = 1000)
    @JsonDeserialize(using = StrictStringDeserializer.class)
    private String description;

    @NotNull
    @Size(max = 10)
    @JsonDeserialize(contentUsing = StrictStringDeserializer.class)
    private List<@NotBlank @Size(min = 1, max = 40) String> causeTags;

    @NotNull
    @Positive
    @JsonDeserialize(using = StrictLongDeserializer.class)
    private Long ownerId;

    public VolunteerShiftReplaceRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title == null ? null : title.strip();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description =
                description == null ? null : description.strip();
    }

    public List<String> getCauseTags() {
        return causeTags;
    }

    public void setCauseTags(List<String> causeTags) {
        this.causeTags = causeTags == null
                ? null
                : causeTags.stream()
                        .map(tag -> tag == null ? null : tag.strip())
                        .toList();
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
