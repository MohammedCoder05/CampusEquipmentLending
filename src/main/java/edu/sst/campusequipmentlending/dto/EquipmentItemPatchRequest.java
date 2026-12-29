package edu.sst.campusequipmentlending.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.campusequipmentlending.validation.TrimmedLength;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public class EquipmentItemPatchRequest {

    @TrimmedLength(min = 2, max = 100, message = "name must be 2 to 100 characters after trimming")
    private String name;

    @TrimmedLength(min = 5, max = 1000, message = "description must be 5 to 1000 characters after trimming")
    private String description;

    @Size(max = 10, message = "tags must contain at most 10 items")
    private List<
            @NotBlank(message = "tag must not be blank")
            @TrimmedLength(min = 1, max = 40, message = "each tag must be 1 to 40 characters after trimming")
            String> tags;

    @Positive(message = "ownerId must be a positive integer")
    private Long ownerId;

    @JsonIgnore
    private boolean nameProvided;

    @JsonIgnore
    private boolean descriptionProvided;

    @JsonIgnore
    private boolean tagsProvided;

    @JsonIgnore
    private boolean ownerIdProvided;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.nameProvided = true;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionProvided = true;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
        this.tagsProvided = true;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdProvided = true;
    }

    @JsonIgnore
    public boolean isNameProvided() {
        return nameProvided;
    }

    @JsonIgnore
    public boolean isDescriptionProvided() {
        return descriptionProvided;
    }

    @JsonIgnore
    public boolean isTagsProvided() {
        return tagsProvided;
    }

    @JsonIgnore
    public boolean isOwnerIdProvided() {
        return ownerIdProvided;
    }
}
