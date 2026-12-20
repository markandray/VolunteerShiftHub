package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

public class VolunteerShiftPatchRequest {

    @Pattern(regexp = "(?s).*\\S.*")
    @Size(max = 255)
    private String title;

    @Pattern(regexp = "(?s).*\\S.*")
    private String description;

    private Set<@NotBlank @Size(max = 255) String> causeTags;

    @Positive
    private Long ownerId;

    public VolunteerShiftPatchRequest() {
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

    public Set<String> getCauseTags() {
        return causeTags;
    }

    public void setCauseTags(Set<String> causeTags) {
        this.causeTags = causeTags;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
