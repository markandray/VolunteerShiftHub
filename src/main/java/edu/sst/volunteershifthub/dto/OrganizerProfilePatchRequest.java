package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public class OrganizerProfilePatchRequest {

    @Pattern(regexp = "(?s).*\\S.*")
    @Size(max = 255)
    private String organizationName;

    @Email
    @Pattern(regexp = "(?s).*\\S.*")
    @Size(max = 255)
    private String email;

    @Pattern(regexp = "(?s).*\\S.*")
    private String mission;

    private Set<@NotBlank @Size(max = 255) String> causes;

    public OrganizerProfilePatchRequest() {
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
