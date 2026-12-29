package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPageResponse;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.EquipmentItemNotFoundException;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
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
        return toResponse(itemRepository.saveAndFlush(item));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse findAll(int page, int size) {
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(itemRepository.findAll(pageable));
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
                throw new InvalidRequestException("name must not be null");
            }
            existing.setName(normalizeRequiredText(request.getName(), "name"));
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

        if (request.isOwnerIdProvided()) {
            if (request.getOwnerId() == null) {
                throw new InvalidRequestException("ownerId must not be null");
            }
            existing.setOwner(findOwnerById(request.getOwnerId()));
        }

        return toResponse(itemRepository.saveAndFlush(existing));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = normalizeRequiredText(tag, "tag");
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(itemRepository.findDistinctByTag(normalizedTag, pageable));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse findByOwnerId(Long ownerId, int page, int size) {
        findOwnerById(ownerId);
        Pageable pageable = buildPageable(page, size);
        return toPageResponse(itemRepository.findByOwner_Id(ownerId, pageable));
    }

    private EquipmentItem findEntityById(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new EquipmentItemNotFoundException(id));
    }

    private LendingDeskProfile findOwnerById(Long ownerId) {
        if (ownerId == null || ownerId <= 0) {
            throw new InvalidRequestException("ownerId must be a positive integer");
        }
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(
                        "Owning lending desk profile not found: " + ownerId
                ));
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

    private EquipmentItemResponse toResponse(EquipmentItem item) {
        return new EquipmentItemResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                new ArrayList<>(item.getTags()),
                item.getOwner().getId()
        );
    }

    private EquipmentItemPageResponse toPageResponse(Page<EquipmentItem> page) {
        List<EquipmentItemResponse> content = page.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean noMatches = page.getTotalElements() == 0;
        boolean first = noMatches || page.isFirst();
        boolean last = noMatches || page.isLast();
        return new EquipmentItemPageResponse(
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
