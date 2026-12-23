package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class OrganizerProfileReplaceRequest {

    @NotBlank
    @Size(min = 2, max = 100)
    private String organizationName;

    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    @NotBlank
    @Size(min = 5, max = 1000)
    private String mission;

    @NotNull
    @Size(max = 10)
    private List<@NotBlank @Size(min = 1, max = 40) String> causes;

    public OrganizerProfileReplaceRequest() {
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName == null
                ? null : organizationName.strip();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null
                ? null : email.strip();
    }

    public String getMission() {
        return mission;
    }

    public void setMission(String mission) {
        this.mission = mission == null
                ? null : mission.strip();
    }

    public List<String> getCauses() {
        return causes;
    }

    public void setCauses(List<String> causes) {
        this.causes = causes == null
                ? null
                : causes.stream()
                        .map(cause -> cause == null
                                ? null : cause.strip())
                        .toList();
    }
}
