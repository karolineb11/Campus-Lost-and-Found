
package com.campus.lostfound.repository;

import com.campus.lostfound.model.FoundItem;
import com.campus.lostfound.model.ItemType;
import com.campus.lostfound.model.ItemStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FoundItemRepository extends JpaRepository<FoundItem, Long> {

    // Get all active items
    List<FoundItem> findByDeletedFalse();

    // Get Lost or Found items
    List<FoundItem> findByTypeAndDeletedFalse(ItemType type);

    // Get items created by a particular student
    List<FoundItem> findByCreatedBy_IdAndDeletedFalse(Long userId);

    // Filter items by type and status
    List<FoundItem> findByTypeAndStatusAndDeletedFalse(
            ItemType type,
            ItemStatus status
    );

    // Search active items by title, category or location
    List<FoundItem>
    findByTitleContainingIgnoreCaseAndDeletedFalseOrCategoryContainingIgnoreCaseAndDeletedFalseOrLocationContainingIgnoreCaseAndDeletedFalse(
            String title,
            String category,
            String location
    );

}
