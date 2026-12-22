package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class LendingDeskProfileService {

    private final LendingDeskProfileRepository profileRepository;

    public LendingDeskProfileService(LendingDeskProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        String name = normalizeRequiredText(request.getName(), "name");
        String email = normalizeEmail(request.getEmail());
        String description = normalizeRequiredText(request.getDescription(), "description");
        Set<String> tags = normalizeTags(request.getTags());

        ensureEmailAvailable(email, null);

        LendingDeskProfile profile = new LendingDeskProfile(name, email, description, tags);
        LendingDeskProfile saved = saveProfile(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> findAll() {
        return profileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LendingDeskProfileResponse findById(Long id) {
        return toResponse(findEntityById(id));
    }

    @Transactional
    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile existing = findEntityById(id);

        String name = normalizeRequiredText(request.getName(), "name");
        String email = normalizeEmail(request.getEmail());
        String description = normalizeRequiredText(request.getDescription(), "description");
        Set<String> tags = normalizeTags(request.getTags());

        ensureEmailAvailable(email, id);

        existing.setName(name);
        existing.setEmail(email);
        existing.setDescription(description);
        existing.setTags(tags);

        return toResponse(saveProfile(existing));
    }

    @Transactional
    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile existing = findEntityById(id);

        if (request.isNameProvided()) {
            if (request.getName() == null) {
                throw badRequest("name must not be null");
            }
            existing.setName(normalizeRequiredText(request.getName(), "name"));
        }

        if (request.isEmailProvided()) {
            if (request.getEmail() == null) {
                throw badRequest("email must not be null");
            }
            String email = normalizeEmail(request.getEmail());
            ensureEmailAvailable(email, id);
            existing.setEmail(email);
        }

        if (request.isDescriptionProvided()) {
            if (request.getDescription() == null) {
                throw badRequest("description must not be null");
            }
            existing.setDescription(normalizeRequiredText(request.getDescription(), "description"));
        }

        if (request.isTagsProvided()) {
            if (request.getTags() == null) {
                throw badRequest("tags must not be null");
            }
            existing.setTags(normalizeTags(request.getTags()));
        }

        return toResponse(saveProfile(existing));
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> searchByTag(String tag) {
        String normalizedTag = normalizeRequiredText(tag, "tag");
        return profileRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    private LendingDeskProfile findEntityById(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Lending desk profile not found: " + id
                ));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        profileRepository.findByEmailIgnoreCase(email).ifPresent(found -> {
            if (currentId == null || !found.getId().equals(currentId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Contact email is already in use: " + email
                );
            }
        });
    }

    private LendingDeskProfile saveProfile(LendingDeskProfile profile) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Contact email is already in use: " + profile.getEmail(), ex
            );
        }
    }

    private String normalizeRequiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw badRequest(fieldName + " must not be blank");
        }
        return value.trim();
    }

    private String normalizeEmail(String value) {
        return normalizeRequiredText(value, "email").toLowerCase(Locale.ROOT);
    }

    private Set<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null) {
            throw badRequest("tags must not be null");
        }
        Set<String> normalized = new LinkedHashSet<>();
        Set<String> seenLower = new HashSet<>();
        for (String tag : rawTags) {
            if (tag == null || tag.isBlank()) {
                throw badRequest("tags must not contain null or blank values");
            }
            String trimmed = tag.trim();
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (seenLower.add(lower)) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        return new LendingDeskProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getDescription(),
                new ArrayList<>(profile.getTags())
        );
    }
}
