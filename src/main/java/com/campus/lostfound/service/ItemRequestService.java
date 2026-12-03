
package com.campus.lostfound.service;

import com.campus.lostfound.model.*;
import com.campus.lostfound.repository.FoundItemRepository;
import com.campus.lostfound.repository.ItemRequestRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ItemRequestService {

    private final ItemRequestRepository requestRepository;
    private final FoundItemRepository itemRepository;

    public ItemRequestService(
            ItemRequestRepository requestRepository,
            FoundItemRepository itemRepository) {

        this.requestRepository = requestRepository;
        this.itemRepository = itemRepository;
    }

    // Student submits a request
    @Transactional
    public ItemRequest submitRequest(
            Long itemId,
            UserAccount requester,
            RequestType requestType) {

        if (requester == null || requester.getId() == null) {
            throw new IllegalArgumentException("Valid student account required.");
        }

        if (requestType == null) {
            throw new IllegalArgumentException("Select a request type.");
        }

        FoundItem item = itemRepository.findById(itemId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Item not found."));

        if (item.isDeleted()) {
            throw new IllegalArgumentException("This item is no longer available.");
        }

        // Students cannot request their own reports
        if (item.getCreatedBy() != null
                && item.getCreatedBy().getId().equals(requester.getId())) {

            throw new IllegalArgumentException(
                    "You cannot submit a request for your own report.");
        }

        // Validate request type according to item type
        if (item.getType() == ItemType.LOST) {

            if (requestType != RequestType.FOUND_REPORT) {
                throw new IllegalArgumentException(
                        "Lost items only accept found-item reports.");
            }

            if (item.getStatus() != ItemStatus.OPEN) {
                throw new IllegalArgumentException(
                        "This lost-item report is no longer open.");
            }

        } else if (item.getType() == ItemType.FOUND) {

            if (requestType != RequestType.CLAIM) {
                throw new IllegalArgumentException(
                        "Found items only accept claim requests.");
            }

            if (item.getStatus() != ItemStatus.AVAILABLE) {
                throw new IllegalArgumentException(
                        "This found item is no longer available.");
            }
        }

        boolean duplicate = requestRepository
                .existsByItem_IdAndRequester_IdAndRequestTypeAndStatus(
                        itemId,
                        requester.getId(),
                        requestType,
                        RequestStatus.PENDING
                );

        if (duplicate) {
            throw new IllegalArgumentException(
                    "You already have a pending request for this item.");
        }

        ItemRequest request = new ItemRequest();

        request.setItem(item);
        request.setRequester(requester);
        request.setRequestType(requestType);
        request.setStatus(RequestStatus.PENDING);

        return requestRepository.save(request);
    }

    // Admin views pending requests
    @Transactional(readOnly = true)
    public List<ItemRequest> getPendingRequests() {

        return requestRepository.findByStatusOrderByCreatedAtDesc(
                RequestStatus.PENDING
        );
    }

    // Student views their own requests
    @Transactional(readOnly = true)
    public List<ItemRequest> getMyRequests(Long userId) {

        return requestRepository
                .findByRequester_IdOrderByCreatedAtDesc(userId);
    }

    // Admin approves a request
    @Transactional
    public ItemRequest approveRequest(Long requestId, String adminNote) {

        ItemRequest request = getPendingRequest(requestId);

        FoundItem item = request.getItem();

        if (item.isDeleted()) {
            throw new IllegalArgumentException(
                    "Cannot approve a request for a deleted item.");
        }

        if (request.getRequestType() == RequestType.FOUND_REPORT) {

            if (item.getType() != ItemType.LOST
                    || item.getStatus() != ItemStatus.OPEN) {

                throw new IllegalArgumentException(
                        "This lost-item report is no longer open.");
            }

            item.setStatus(ItemStatus.RETURNED);

        } else if (request.getRequestType() == RequestType.CLAIM) {

            if (item.getType() != ItemType.FOUND
                    || item.getStatus() != ItemStatus.AVAILABLE) {

                throw new IllegalArgumentException(
                        "This found item is no longer available.");
            }

            item.setStatus(ItemStatus.CLAIMED);
        }

        itemRepository.save(item);

        request.setStatus(RequestStatus.APPROVED);
        request.setAdminNote(adminNote);
        request.setReviewedAt(LocalDateTime.now());

        return requestRepository.save(request);
    }

    // Admin rejects a request
    @Transactional
    public ItemRequest rejectRequest(Long requestId, String adminNote) {

        ItemRequest request = getPendingRequest(requestId);

        request.setStatus(RequestStatus.REJECTED);
        request.setAdminNote(adminNote);
        request.setReviewedAt(LocalDateTime.now());

        return requestRepository.save(request);
    }

    private ItemRequest getPendingRequest(Long requestId) {

        ItemRequest request = requestRepository.findById(requestId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Request not found."));

        if (request.getStatus() != RequestStatus.PENDING) {
            throw new IllegalArgumentException(
                    "This request has already been reviewed.");
        }

        return request;
    }
}
