package edu.sst.campusequipmentlending.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.campusequipmentlending.validation.TrimmedLength;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class LendingDeskProfilePatchRequest {

    @TrimmedLength(min = 2, max = 100, message = "name must be 2 to 100 characters after trimming")
    private String name;

    @Email(message = "email must be a valid email address")
    @TrimmedLength(min = 1, max = 254, message = "email must be at most 254 characters")
    private String email;

    @TrimmedLength(min = 5, max = 1000, message = "description must be 5 to 1000 characters after trimming")
    private String description;

    @Size(max = 10, message = "tags must contain at most 10 items")
    private List<
            @NotBlank(message = "tag must not be blank")
            @TrimmedLength(min = 1, max = 40, message = "each tag must be 1 to 40 characters after trimming")
            String> tags;

    @JsonIgnore
    private boolean nameProvided;

    @JsonIgnore
    private boolean emailProvided;

    @JsonIgnore
    private boolean descriptionProvided;

    @JsonIgnore
    private boolean tagsProvided;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.nameProvided = true;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailProvided = true;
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

    @JsonIgnore
    public boolean isNameProvided() {
        return nameProvided;
    }

    @JsonIgnore
    public boolean isEmailProvided() {
        return emailProvided;
    }

    @JsonIgnore
    public boolean isDescriptionProvided() {
        return descriptionProvided;
    }

    @JsonIgnore
    public boolean isTagsProvided() {
        return tagsProvided;
    }
}
