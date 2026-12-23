package edu.sst.volunteershifthub.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import tools.jackson.databind.annotation.JsonDeserialize;

import java.util.List;

public class VolunteerShiftPatchRequest {

    @Pattern(regexp = "(?s).*\\S.*")
    @Size(min = 2, max = 100)
    @JsonDeserialize(using = StrictStringDeserializer.class)
    private String title;

    @Pattern(regexp = "(?s).*\\S.*")
    @Size(min = 5, max = 1000)
    @JsonDeserialize(using = StrictStringDeserializer.class)
    private String description;

    @Size(max = 10)
    @JsonDeserialize(contentUsing = StrictStringDeserializer.class)
    private List<@NotBlank @Size(min = 1, max = 40) String> causeTags;

    @Positive
    @JsonDeserialize(using = StrictLongDeserializer.class)
    private Long ownerId;

    public VolunteerShiftPatchRequest() {
    }

    public String getTitle() {
        return title;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setTitle(String title) {
        this.title = title == null ? null : title.strip();
    }

    public String getDescription() {
        return description;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setDescription(String description) {
        this.description =
                description == null ? null : description.strip();
    }

    public List<String> getCauseTags() {
        return causeTags;
    }

    @JsonSetter(nulls = Nulls.FAIL)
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

    @JsonSetter(nulls = Nulls.FAIL)
    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
