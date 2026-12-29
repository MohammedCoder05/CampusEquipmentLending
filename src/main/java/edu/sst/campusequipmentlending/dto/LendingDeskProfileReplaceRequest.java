package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.TrimmedLength;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class LendingDeskProfileReplaceRequest {

    @NotBlank(message = "name must not be blank")
    @TrimmedLength(min = 2, max = 100, message = "name must be 2 to 100 characters after trimming")
    private String name;

    @NotBlank(message = "email must not be blank")
    @Email(message = "email must be a valid email address")
    @TrimmedLength(min = 1, max = 254, message = "email must be at most 254 characters")
    private String email;

    @NotBlank(message = "description must not be blank")
    @TrimmedLength(min = 5, max = 1000, message = "description must be 5 to 1000 characters after trimming")
    private String description;

    @NotNull(message = "tags must not be null")
    @Size(max = 10, message = "tags must contain at most 10 items")
    private List<
            @NotBlank(message = "tag must not be blank")
            @TrimmedLength(min = 1, max = 40, message = "each tag must be 1 to 40 characters after trimming")
            String> tags;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }
}
