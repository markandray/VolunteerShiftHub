package edu.sst.volunteershifthub.dto;

import java.util.Set;

public class VolunteerShiftResponse {

    private final Long id;
    private final String title;
    private final String description;
    private final Set<String> causeTags;
    private final Long ownerId;

    public VolunteerShiftResponse(
            Long id,
            String title,
            String description,
            Set<String> causeTags,
            Long ownerId) {

        this.id = id;
        this.title = title;
        this.description = description;
        this.causeTags = Set.copyOf(causeTags);
        this.ownerId = ownerId;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Set<String> getCauseTags() {
        return causeTags;
    }

    public Long getOwnerId() {
        return ownerId;
    }
}
