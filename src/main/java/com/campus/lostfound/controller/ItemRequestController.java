
package com.campus.lostfound.controller;

import com.campus.lostfound.model.RequestType;
import com.campus.lostfound.model.UserAccount;
import com.campus.lostfound.repository.UserAccountRepository;
import com.campus.lostfound.service.ItemRequestService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ItemRequestController {

    private final ItemRequestService requestService;
    private final UserAccountRepository users;

    public ItemRequestController(
            ItemRequestService requestService,
            UserAccountRepository users) {
        this.requestService = requestService;
        this.users = users;
    }

    private UserAccount currentUser(Authentication authentication) {
        return users.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new IllegalArgumentException("Account not found."));
    }

    @PostMapping("/items/{id}/request")
    public String submitRequest(
            @PathVariable Long id,
            @RequestParam("requestType") RequestType requestType,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            UserAccount user = currentUser(authentication);

            if (!"STUDENT".equals(user.getRole())) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage", "Only students can submit requests.");
                return "redirect:/items/" + id;
            }

            requestService.submitRequest(id, user, requestType);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your request has been submitted successfully.");

        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", ex.getMessage());
        }

        return "redirect:/items/" + id;
    }

    @GetMapping("/my-requests")
    public String myRequests(Authentication authentication, Model model) {
        UserAccount user = currentUser(authentication);
        model.addAttribute("requests",
                requestService.getMyRequests(user.getId()));
        return "my-requests";
    }

    @GetMapping("/admin/requests")
    public String adminRequests(Model model) {
        model.addAttribute("requests",
                requestService.getPendingRequests());
        return "admin/requests";
    }

    @PostMapping("/admin/requests/{id}/approve")
    public String approveRequest(
            @PathVariable Long id,
            @RequestParam(required = false) String adminNote,
            RedirectAttributes redirectAttributes) {
        requestService.approveRequest(id, adminNote);
        redirectAttributes.addFlashAttribute(
                "successMessage", "Request approved successfully.");
        return "redirect:/admin/requests";
    }

    @PostMapping("/admin/requests/{id}/reject")
    public String rejectRequest(
            @PathVariable Long id,
            @RequestParam(required = false) String adminNote,
            RedirectAttributes redirectAttributes) {
        requestService.rejectRequest(id, adminNote);
        redirectAttributes.addFlashAttribute(
                "successMessage", "Request rejected.");
        return "redirect:/admin/requests";
    }
}
