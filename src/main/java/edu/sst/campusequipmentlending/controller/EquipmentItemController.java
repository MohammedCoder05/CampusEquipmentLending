package edu.sst.campusequipmentlending.controller;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPageResponse;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.service.EquipmentItemService;
import edu.sst.campusequipmentlending.validation.TrimmedLength;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/listings")
public class EquipmentItemController {

    private final EquipmentItemService itemService;

    public EquipmentItemController(EquipmentItemService itemService) {
        this.itemService = itemService;
    }

    @PostMapping
    public ResponseEntity<EquipmentItemResponse> create(
            @Valid @RequestBody EquipmentItemCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(itemService.create(request));
    }

    @GetMapping
    public ResponseEntity<EquipmentItemPageResponse> findAll(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page must be at least 0") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "size must be between 1 and 100")
            @Max(value = 100, message = "size must be between 1 and 100") int size
    ) {
        return ResponseEntity.ok(itemService.findAll(page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EquipmentItemResponse> findById(
            @PathVariable @Positive(message = "id must be a positive integer") Long id
    ) {
        return ResponseEntity.ok(itemService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EquipmentItemResponse> replace(
            @PathVariable @Positive(message = "id must be a positive integer") Long id,
            @Valid @RequestBody EquipmentItemReplaceRequest request
    ) {
        return ResponseEntity.ok(itemService.replace(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<EquipmentItemResponse> patch(
            @PathVariable @Positive(message = "id must be a positive integer") Long id,
            @Valid @RequestBody EquipmentItemPatchRequest request
    ) {
        return ResponseEntity.ok(itemService.patch(id, request));
    }

    @GetMapping("/search")
    public ResponseEntity<EquipmentItemPageResponse> searchByTag(
            @RequestParam
            @NotBlank(message = "tag must not be blank")
            @TrimmedLength(min = 1, max = 40, message = "tag must be 1 to 40 characters after trimming") String tag,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page must be at least 0") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "size must be between 1 and 100")
            @Max(value = 100, message = "size must be between 1 and 100") int size
    ) {
        return ResponseEntity.ok(itemService.searchByTag(tag, page, size));
    }

    @GetMapping("/by-owner/{ownerId}")
    public ResponseEntity<EquipmentItemPageResponse> findByOwnerId(
            @PathVariable @Positive(message = "ownerId must be a positive integer") Long ownerId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page must be at least 0") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "size must be between 1 and 100")
            @Max(value = 100, message = "size must be between 1 and 100") int size
    ) {
        return ResponseEntity.ok(itemService.findByOwnerId(ownerId, page, size));
    }
}
