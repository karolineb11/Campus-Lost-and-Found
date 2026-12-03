
package com.campus.lostfound.service;

import com.campus.lostfound.model.FoundItem;
import com.campus.lostfound.model.ItemStatus;
import com.campus.lostfound.model.ItemType;
import com.campus.lostfound.model.UserAccount;
import com.campus.lostfound.repository.FoundItemRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;

@Service
public class FoundItemService {

    private final FoundItemRepository repository;
    private final Path uploadDirectory;

    public FoundItemService(
            FoundItemRepository repository,
            @Value("${app.upload-dir:uploads}") String uploadDir) {

        this.repository = repository;
        this.uploadDirectory = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize();
    }

    // IMAGE UPLOAD AND VALIDATION
    public String saveImage(MultipartFile image) throws IOException {

        if (image == null || image.isEmpty()) {
            return null;
        }

        String original = image.getOriginalFilename() == null
                ? ""
                : image.getOriginalFilename();

        String extension = original.contains(".")
                ? original.substring(original.lastIndexOf('.') + 1)
                        .toLowerCase()
                : "";

        if (!List.of("jpg", "jpeg", "png").contains(extension)) {
            throw new IllegalArgumentException(
                    "Only JPG, JPEG and PNG images are allowed.");
        }

        String contentType = image.getContentType() == null
                ? ""
                : image.getContentType().toLowerCase();

        if (!List.of("image/jpeg", "image/png").contains(contentType)) {
            throw new IllegalArgumentException(
                    "Unsupported image format.");
        }

        try (InputStream input = image.getInputStream()) {
            if (ImageIO.read(input) == null) {
                throw new IllegalArgumentException(
                        "Invalid image file.");
            }
        }

        Files.createDirectories(uploadDirectory);

        String filename = UUID.randomUUID() + "." + extension;

        Path destination = uploadDirectory.resolve(filename).normalize();

        if (!destination.getParent().equals(uploadDirectory)) {
            throw new IllegalArgumentException("Invalid image path.");
        }

        image.transferTo(destination);

        return "/uploads/" + filename;
    }

    // GET ALL ACTIVE ITEMS
    public List<FoundItem> getAllItems() {
        return repository.findByDeletedFalse();
    }

    // GET LOST ITEMS
    public List<FoundItem> getLostItems() {
        return repository.findByTypeAndDeletedFalse(ItemType.LOST);
    }

    // GET FOUND ITEMS
    public List<FoundItem> getFoundItems() {
        return repository.findByTypeAndDeletedFalse(ItemType.FOUND);
    }

    // GET CURRENT USER'S ITEMS
    public List<FoundItem> getMyItems(Long userId) {
        return repository.findByCreatedBy_IdAndDeletedFalse(userId);
    }

    // SEARCH ACTIVE ITEMS
    public List<FoundItem> searchItems(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return getAllItems();
        }

        String search = keyword.trim();

        return repository
                .findByTitleContainingIgnoreCaseAndDeletedFalseOrCategoryContainingIgnoreCaseAndDeletedFalseOrLocationContainingIgnoreCaseAndDeletedFalse(
                        search, search, search);
    }

    // CREATE ITEM
    public FoundItem createItem(FoundItem item, UserAccount owner) {

        if (owner == null || owner.getId() == null) {
            throw new IllegalArgumentException(
                    "Valid student account required.");
        }

        if (item.getType() == null) {
            throw new IllegalArgumentException(
                    "Select Lost or Found.");
        }

        item.setId(null);
        item.setCreatedBy(owner);
        item.setDeleted(false);

        item.setStatus(
                item.getType() == ItemType.LOST
                        ? ItemStatus.OPEN
                        : ItemStatus.AVAILABLE
        );

        return repository.save(item);
    }

    // FIND ACTIVE ITEM
    public FoundItem getItemById(Long id) {

        FoundItem item = repository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Item not found."));

        if (item.isDeleted()) {
            throw new IllegalArgumentException("Item not found.");
        }

        return item;
    }

    // STUDENT EDIT: ONLY OWN ITEM
    @Transactional
    public FoundItem updateOwnItem(
            Long itemId,
            Long userId,
            FoundItem submitted,
            String newImagePath) {

        FoundItem existing = getItemById(itemId);

        if (existing.getCreatedBy() == null
                || !existing.getCreatedBy().getId().equals(userId)) {
            throw new SecurityException(
                    "You cannot edit another student's report.");
        }

        copyEditableFields(existing, submitted, newImagePath);

        return repository.save(existing);
    }

    // ADMIN EDIT: ANY ITEM
    @Transactional
    public FoundItem adminUpdateItem(
            Long itemId,
            FoundItem submitted,
            String newImagePath) {

        FoundItem existing = getItemById(itemId);

        copyEditableFields(existing, submitted, newImagePath);

        return repository.save(existing);
    }

    // COPY ONLY ALLOWED FIELDS.
    // Never accept submitted owner, ID, deleted flag or status.
    private void copyEditableFields(
            FoundItem existing,
            FoundItem submitted,
            String newImagePath) {

        if (submitted.getTitle() == null
                || submitted.getTitle().isBlank()) {
            throw new IllegalArgumentException(
                    "Enter the item title.");
        }

        if (submitted.getType() == null) {
            throw new IllegalArgumentException(
                    "Select Lost or Found.");
        }

        existing.setTitle(submitted.getTitle().trim());
        existing.setDescription(submitted.getDescription());
        existing.setCategory(submitted.getCategory());
        existing.setLocation(submitted.getLocation());
        existing.setDateReported(submitted.getDateReported());
        existing.setContactName(submitted.getContactName());
        existing.setContactEmail(submitted.getContactEmail());

        // Do not change type after creation.
        if (submitted.getType() != existing.getType()) {
            throw new IllegalArgumentException(
                    "Report type cannot be changed after creation.");
        }

        // Keep existing image when no new image is uploaded.
        if (newImagePath != null && !newImagePath.isBlank()) {
            existing.setImagePath(newImagePath);
        }
    }

    // STUDENT DELETE: OWN ITEM ONLY
    public void deleteOwnItem(Long itemId, Long userId) {

        FoundItem item = getItemById(itemId);

        if (item.getCreatedBy() == null
                || !item.getCreatedBy().getId().equals(userId)) {
            throw new SecurityException(
                    "You cannot delete another student's report.");
        }

        item.setDeleted(true);
        repository.save(item);
    }

    // ADMIN DELETE: ANY ITEM
    public void adminDeleteItem(Long itemId) {

        FoundItem item = getItemById(itemId);

        item.setDeleted(true);

        repository.save(item);
    }

    // ADMIN STATUS UPDATE
    public FoundItem updateStatus(Long id, ItemStatus newStatus) {

        FoundItem item = getItemById(id);

        validateStatus(item.getType(), newStatus);

        item.setStatus(newStatus);

        return repository.save(item);
    }

    // VALIDATE STATUS BASED ON ITEM TYPE
    private void validateStatus(
            ItemType type,
            ItemStatus status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Select a valid status.");
        }

        if (type == ItemType.LOST
                && status != ItemStatus.OPEN
                && status != ItemStatus.RETURNED) {

            throw new IllegalArgumentException(
                    "Lost items can only be OPEN or RETURNED.");
        }

        if (type == ItemType.FOUND
                && status != ItemStatus.AVAILABLE
                && status != ItemStatus.CLAIMED) {

            throw new IllegalArgumentException(
                    "Found items can only be AVAILABLE or CLAIMED.");
        }
    }

    // COUNTS
    public long countAll() {
        return repository.findByDeletedFalse().size();
    }

    public long countByType(String type) {

        try {
            ItemType itemType = ItemType.valueOf(
                    type.toUpperCase());

            return repository
                    .findByTypeAndDeletedFalse(itemType).size();

        } catch (IllegalArgumentException exception) {
            return 0;
        }
    }

    public long countOpen() {

        return getAllItems().stream()
                .filter(item ->
                        item.getStatus() == ItemStatus.OPEN
                        || item.getStatus() == ItemStatus.AVAILABLE)
                .count();
    }
}
