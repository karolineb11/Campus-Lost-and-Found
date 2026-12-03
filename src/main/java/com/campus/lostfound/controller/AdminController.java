package com.campus.lostfound.controller;

import com.campus.lostfound.model.FoundItem;
import com.campus.lostfound.model.ItemStatus;
import com.campus.lostfound.model.ItemType;
import com.campus.lostfound.model.UserAccount;
import com.campus.lostfound.repository.UserAccountRepository;
import com.campus.lostfound.service.FoundItemService;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final FoundItemService service;
    private final UserAccountRepository users;

    public AdminController(
            FoundItemService service,
            UserAccountRepository users) {
        this.service = service;
        this.users = users;
    }

    // ADMIN DASHBOARD
    @GetMapping("/dashboard")
    public String dashboard(Model model) {

        model.addAttribute("totalCount", service.countAll());
        model.addAttribute("lostCount", service.countByType("LOST"));
        model.addAttribute("foundCount", service.countByType("FOUND"));
        model.addAttribute("openCount", service.countOpen());
        model.addAttribute("items", service.getAllItems());

        return "admin/dashboard";
    }

    // ALL REPORTS
    @GetMapping("/reports")
    public String reports(Model model) {

        model.addAttribute("items", service.getAllItems());

        return "admin/reports";
    }

    // ADMIN EDIT FORM
    @GetMapping("/items/{id}/edit")
    public String editItemForm(
            @PathVariable Long id,
            Model model) {

        FoundItem item = service.getItemById(id);

        model.addAttribute("item", item);
        model.addAttribute("types", ItemType.values());
        model.addAttribute("editMode", true);
        model.addAttribute("adminEdit", true);

        return "item-form";
    }

    // ADMIN UPDATE REPORT
    @PostMapping("/items/{id}/edit")
    public String updateItem(
            @PathVariable Long id,
            @ModelAttribute("item") FoundItem submittedItem,
            @RequestParam(value = "imageFile", required = false)
            MultipartFile imageFile,
            RedirectAttributes redirectAttributes) {

        try {
            String newImagePath = null;

            if (imageFile != null && !imageFile.isEmpty()) {
                newImagePath = service.saveImage(imageFile);
            }

            service.adminUpdateItem(id, submittedItem, newImagePath);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Item updated successfully.");

            return "redirect:/admin/reports";

        } catch (IOException | IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage());

            return "redirect:/admin/items/" + id + "/edit";
        }
    }

    // UPDATE REPORT STATUS
    @PostMapping("/items/{id}/status")
    public String updateStatus(
            @PathVariable Long id,
            @RequestParam ItemStatus status,
            RedirectAttributes redirectAttributes) {

        service.updateStatus(id, status);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Item status updated successfully.");

        return "redirect:/admin/reports";
    }

    // DELETE REPORT
    @PostMapping("/items/{id}/delete")
    public String deleteItem(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        service.adminDeleteItem(id);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Item deleted successfully.");

        return "redirect:/admin/reports";
    }

    // USER MANAGEMENT PAGE
    @GetMapping("/users")
    public String usersPage(
            @RequestParam(required = false) String keyword,
            Model model) {

        List<UserAccount> userList;

        if (keyword == null || keyword.isBlank()) {
            userList = users.findAllByOrderByIdDesc();
        } else {
            userList = users
                    .findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                            keyword.trim(),
                            keyword.trim());
        }

        model.addAttribute("users", userList);
        model.addAttribute("keyword",
                keyword == null ? "" : keyword);

        return "admin/users";
    }

    // ACTIVATE / DEACTIVATE STUDENT
    @PostMapping("/users/{id}/toggle")
    public String toggleUser(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        UserAccount targetUser = users.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found."));

        UserAccount loggedInUser = users
                .findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new IllegalArgumentException("Admin account not found."));

        if (targetUser.getId().equals(loggedInUser.getId())) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "You cannot deactivate your own account.");

            return "redirect:/admin/users";
        }

        if (!"STUDENT".equals(targetUser.getRole())) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Admin accounts cannot be changed here.");

            return "redirect:/admin/users";
        }

        targetUser.setActive(!targetUser.isActive());
        users.save(targetUser);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                targetUser.isActive()
                        ? "Student account activated."
                        : "Student account deactivated.");

        return "redirect:/admin/users";
    }
}