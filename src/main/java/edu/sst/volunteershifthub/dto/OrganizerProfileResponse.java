package edu.sst.volunteershifthub.dto;

import java.util.Set;

public class OrganizerProfileResponse {

    private final Long id;
    private final String organizationName;
    private final String email;
    private final String mission;
    private final Set<String> causes;

    public OrganizerProfileResponse(
            Long id,
            String organizationName,
            String email,
            String mission,
            Set<String> causes) {

        this.id = id;
        this.organizationName = organizationName;
        this.email = email;
        this.mission = mission;
        this.causes = Set.copyOf(causes);
    }

    public Long getId() {
        return id;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public String getEmail() {
        return email;
    }

    public String getMission() {
        return mission;
    }

    public Set<String> getCauses() {
        return causes;
    }
}
