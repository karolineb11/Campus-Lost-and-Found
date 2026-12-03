
package com.campus.lostfound.repository;

import com.campus.lostfound.model.ItemRequest;
import com.campus.lostfound.model.RequestStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItemRequestRepository
        extends JpaRepository<ItemRequest, Long> {

    // All requests waiting for admin review
    List<ItemRequest> findByStatusOrderByCreatedAtDesc(
            RequestStatus status
    );

    // Requests submitted by a particular student
    List<ItemRequest> findByRequester_IdOrderByCreatedAtDesc(
            Long requesterId
    );

    // Requests for a particular item
    List<ItemRequest> findByItem_IdOrderByCreatedAtDesc(
            Long itemId
    );

    // Prevent duplicate pending requests of the same type
    boolean existsByItem_IdAndRequester_IdAndRequestTypeAndStatus(
            Long itemId,
            Long requesterId,
            com.campus.lostfound.model.RequestType requestType,
            RequestStatus status
    );
}
