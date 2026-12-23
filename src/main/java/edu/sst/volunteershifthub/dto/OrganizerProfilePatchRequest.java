package edu.sst.volunteershifthub.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import tools.jackson.databind.annotation.JsonDeserialize;

import java.util.List;

public class OrganizerProfilePatchRequest {

    @Pattern(regexp = "(?s).*\\S.*")
    @Size(min = 2, max = 100)
    @JsonDeserialize(using = StrictStringDeserializer.class)
    private String organizationName;

    @Email
    @Pattern(regexp = "(?s).*\\S.*")
    @Size(max = 254)
    @JsonDeserialize(using = StrictStringDeserializer.class)
    private String email;

    @Pattern(regexp = "(?s).*\\S.*")
    @Size(min = 5, max = 1000)
    @JsonDeserialize(using = StrictStringDeserializer.class)
    private String mission;

    @Size(max = 10)
    @JsonDeserialize(contentUsing = StrictStringDeserializer.class)
    private List<@NotBlank @Size(min = 1, max = 40) String> causes;

    public OrganizerProfilePatchRequest() {
    }

    public String getOrganizationName() {
        return organizationName;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName == null
                ? null : organizationName.strip();
    }

    public String getEmail() {
        return email;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setEmail(String email) {
        this.email = email == null
                ? null : email.strip();
    }

    public String getMission() {
        return mission;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setMission(String mission) {
        this.mission = mission == null
                ? null : mission.strip();
    }

    public List<String> getCauses() {
        return causes;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setCauses(List<String> causes) {
        this.causes = causes == null
                ? null
                : causes.stream()
                        .map(cause -> cause == null
                                ? null : cause.strip())
                        .toList();
    }
}
