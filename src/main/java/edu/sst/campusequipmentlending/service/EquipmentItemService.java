package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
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
public class EquipmentItemService {

    private final EquipmentItemRepository itemRepository;
    private final LendingDeskProfileRepository profileRepository;

    public EquipmentItemService(
            EquipmentItemRepository itemRepository,
            LendingDeskProfileRepository profileRepository
    ) {
        this.itemRepository = itemRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        String name = normalizeRequiredText(request.getName(), "name");
        String description = normalizeRequiredText(request.getDescription(), "description");
        Set<String> tags = normalizeTags(request.getTags());
        LendingDeskProfile owner = findOwnerById(request.getOwnerId());

        EquipmentItem item = new EquipmentItem(name, description, tags, owner);
        EquipmentItem saved = itemRepository.saveAndFlush(item);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> findAll() {
        return itemRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EquipmentItemResponse findById(Long id) {
        return toResponse(findEntityById(id));
    }

    @Transactional
    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem existing = findEntityById(id);

        String name = normalizeRequiredText(request.getName(), "name");
        String description = normalizeRequiredText(request.getDescription(), "description");
        Set<String> tags = normalizeTags(request.getTags());
        LendingDeskProfile owner = findOwnerById(request.getOwnerId());

        existing.setName(name);
        existing.setDescription(description);
        existing.setTags(tags);
        existing.setOwner(owner);

        return toResponse(itemRepository.saveAndFlush(existing));
    }

    @Transactional
    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem existing = findEntityById(id);

        if (request.isNameProvided()) {
            if (request.getName() == null) {
                throw badRequest("name must not be null");
            }
            existing.setName(normalizeRequiredText(request.getName(), "name"));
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

        if (request.isOwnerIdProvided()) {
            if (request.getOwnerId() == null) {
                throw badRequest("ownerId must not be null");
            }
            existing.setOwner(findOwnerById(request.getOwnerId()));
        }

        return toResponse(itemRepository.saveAndFlush(existing));
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> searchByTag(String tag) {
        String normalizedTag = normalizeRequiredText(tag, "tag");
        return itemRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> findByOwnerId(Long ownerId) {
        findOwnerById(ownerId);
        return itemRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private EquipmentItem findEntityById(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Equipment item not found: " + id
                ));
    }

    private LendingDeskProfile findOwnerById(Long ownerId) {
        if (ownerId == null) {
            throw badRequest("ownerId must not be null");
        }
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Owning lending desk profile not found: " + ownerId
                ));
    }

    private String normalizeRequiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw badRequest(fieldName + " must not be blank");
        }
        return value.trim();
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

    private EquipmentItemResponse toResponse(EquipmentItem item) {
        return new EquipmentItemResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                new ArrayList<>(item.getTags()),
                item.getOwner().getId()
        );
    }
}
