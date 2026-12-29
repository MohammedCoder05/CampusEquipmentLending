package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.DuplicateLendingDeskProfileEmailException;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        return toResponse(saveProfile(profile));
    }

    @Transactional(readOnly = true)
    public LendingDeskProfilePageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(profileRepository.findAll(pageable));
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
                throw new InvalidRequestException("name must not be null");
            }
            existing.setName(normalizeRequiredText(request.getName(), "name"));
        }

        if (request.isEmailProvided()) {
            if (request.getEmail() == null) {
                throw new InvalidRequestException("email must not be null");
            }
            String email = normalizeEmail(request.getEmail());
            ensureEmailAvailable(email, id);
            existing.setEmail(email);
        }

        if (request.isDescriptionProvided()) {
            if (request.getDescription() == null) {
                throw new InvalidRequestException("description must not be null");
            }
            existing.setDescription(normalizeRequiredText(request.getDescription(), "description"));
        }

        if (request.isTagsProvided()) {
            if (request.getTags() == null) {
                throw new InvalidRequestException("tags must not be null");
            }
            existing.setTags(normalizeTags(request.getTags()));
        }

        return toResponse(saveProfile(existing));
    }

    @Transactional(readOnly = true)
    public LendingDeskProfilePageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = normalizeRequiredText(tag, "tag");
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(profileRepository.findDistinctByTag(normalizedTag, pageable));
    }

    private LendingDeskProfile findEntityById(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(id));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        profileRepository.findByEmailIgnoreCase(email).ifPresent(found -> {
            if (currentId == null || !found.getId().equals(currentId)) {
                throw new DuplicateLendingDeskProfileEmailException(email);
            }
        });
    }

    private LendingDeskProfile saveProfile(LendingDeskProfile profile) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateLendingDeskProfileEmailException(profile.getEmail(), ex);
        }
    }

    private Pageable buildPageable(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("page must be at least 0");
        }
        if (size < 1 || size > 100) {
            throw new InvalidRequestException("size must be between 1 and 100");
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
    }

    private String normalizeRequiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    private String normalizeEmail(String value) {
        return normalizeRequiredText(value, "email").toLowerCase(Locale.ROOT);
    }

    private Set<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null) {
            throw new InvalidRequestException("tags must not be null");
        }
        if (rawTags.size() > 10) {
            throw new InvalidRequestException("tags must contain at most 10 items");
        }
        Set<String> normalized = new LinkedHashSet<>();
        Set<String> seenLower = new HashSet<>();
        for (String tag : rawTags) {
            if (tag == null || tag.isBlank()) {
                throw new InvalidRequestException("tags must not contain null or blank values");
            }
            String trimmed = tag.trim();
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (seenLower.add(lower)) {
                normalized.add(trimmed);
            }
        }
        return normalized;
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

    private LendingDeskProfilePageResponse toPageResponse(Page<LendingDeskProfile> page) {
        List<LendingDeskProfileResponse> content = page.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean noMatches = page.getTotalElements() == 0;
        boolean first = noMatches || page.isFirst();
        boolean last = noMatches || page.isLast();
        return new LendingDeskProfilePageResponse(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                first,
                last
        );
    }
}
