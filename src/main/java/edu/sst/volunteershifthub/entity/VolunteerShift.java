package edu.sst.volunteershifthub.entity;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "volunteer_shifts")
public class VolunteerShift {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @ElementCollection
    @CollectionTable(
        name = "volunteer_shift_tags",
        joinColumns = @JoinColumn(name = "shift_id")
    )
    @Column(name = "tag", nullable = false)
    private Set<String> causeTags = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private OrganizerProfile owner;

    public VolunteerShift() {
    }

    public Long getId() {
        return id;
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

    public OrganizerProfile getOwner() {
        return owner;
    }

    public void setOwner(OrganizerProfile owner) {
        this.owner = owner;
    }
}
