package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public class OrganizerProfileReplaceRequest {

    @NotBlank
    @Size(max = 255)
    private String organizationName;

    @NotBlank
    @Email
    @Size(max = 255)
    private String email;

    @NotBlank
    private String mission;

    @NotNull
    private Set<@NotBlank @Size(max = 255) String> causes;

    public OrganizerProfileReplaceRequest() {
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMission() {
        return mission;
    }

    public void setMission(String mission) {
        this.mission = mission;
    }

    public Set<String> getCauses() {
        return causes;
    }

    public void setCauses(Set<String> causes) {
        this.causes = causes;
    }
}
