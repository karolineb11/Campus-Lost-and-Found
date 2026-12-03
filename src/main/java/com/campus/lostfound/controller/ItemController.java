
package com.campus.lostfound.controller;

import com.campus.lostfound.model.FoundItem;
import com.campus.lostfound.model.ItemType;
import com.campus.lostfound.model.UserAccount;
import com.campus.lostfound.repository.UserAccountRepository;
import com.campus.lostfound.service.FoundItemService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class ItemController {

    private final FoundItemService service;
    private final UserAccountRepository users;
    private final Validator validator;

    public ItemController(
            FoundItemService service,
            UserAccountRepository users,
            Validator validator) {
        this.service = service;
        this.users = users;
        this.validator = validator;
    }

    private UserAccount currentUser(Authentication authentication) {
        if (authentication == null) {
            throw new IllegalArgumentException("Please log in again.");
        }

        return users.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new IllegalArgumentException("Account not found."));
    }

    private void addFormAttributes(Model model, boolean editMode) {
        model.addAttribute("types", ItemType.values());
        model.addAttribute("editMode", editMode);
        model.addAttribute("adminEdit", false);
    }

    @GetMapping("/")
    public String dashboard(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            Model model) {

        List<FoundItem> items = service.searchItems(keyword);
        String selectedType = null;

        if (type != null && !type.isBlank()) {
            try {
                ItemType itemType =
                        ItemType.valueOf(type.trim().toUpperCase());

                selectedType = itemType.name();

                items = items.stream()
                        .filter(item -> item.getType() == itemType)
                        .collect(Collectors.toList());

            } catch (IllegalArgumentException ex) {
                selectedType = null;
            }
        }

        model.addAttribute("items", items);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("selectedType", selectedType);
        model.addAttribute("totalCount", service.countAll());
        model.addAttribute("lostCount", service.countByType("LOST"));
        model.addAttribute("foundCount", service.countByType("FOUND"));
        model.addAttribute("openCount", service.countOpen());

        return "index";
    }

    @GetMapping("/items/new")
    public String showCreateForm(Model model) {
        FoundItem item = new FoundItem();
        item.setDateReported(LocalDate.now());

        model.addAttribute("item", item);
        addFormAttributes(model, false);

        return "item-form";
    }

    @GetMapping("/items/{id}")
    public String itemDetails(
            @PathVariable Long id,
            Model model) {

        model.addAttribute("item", service.getItemById(id));
        return "item-details";
    }

    @GetMapping("/items/{id}/edit")
    public String showEditForm(
            @PathVariable Long id,
            Authentication authentication,
            Model model) {

        UserAccount user = currentUser(authentication);
        FoundItem item = service.getItemById(id);

        if (item.getCreatedBy() == null ||
                !item.getCreatedBy().getId().equals(user.getId())) {

            throw new org.springframework.security.access.AccessDeniedException(
                    "You can edit only your own reports.");
        }

        model.addAttribute("item", item);
        addFormAttributes(model, true);

        return "item-form";
    }

    @PostMapping("/items/{id}/edit")
    public String updateOwnItem(
            @PathVariable Long id,
            @ModelAttribute("item") FoundItem submittedItem,
            @RequestParam(value = "photo", required = false)
            MultipartFile photo,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        UserAccount user = currentUser(authentication);

        try {
            String newImagePath = null;

            if (photo != null && !photo.isEmpty()) {
                newImagePath = service.saveImage(photo);
            }

            service.updateOwnItem(
                    id, user.getId(), submittedItem, newImagePath);

            redirectAttributes.addFlashAttribute(
                    "successMessage", "Your report has been updated.");

            return "redirect:/items/" + id;

        } catch (IOException | IllegalArgumentException ex) {
            ex.printStackTrace();

            model.addAttribute("item", service.getItemById(id));
            addFormAttributes(model, true);
            model.addAttribute("errorMessage", ex.getMessage());

            return "item-form";
        }
    }

    @PostMapping("/items")
    public String saveItem(
            @ModelAttribute("item") FoundItem item,
            BindingResult result,
            @RequestParam(value = "photo", required = false)
            MultipartFile photo,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            UserAccount owner = currentUser(authentication);

            // Automatically fill logged-in student's details
            item.setContactName(owner.getFullName());
            item.setContactEmail(owner.getEmail());

            // Validate after filling automatic fields
            validator.validate(item, result);

            if (result.hasErrors()) {
                result.getAllErrors().forEach(error ->
                        System.out.println("FORM ERROR: " + error));

                addFormAttributes(model, false);
                return "item-form";
            }

            if (photo != null && !photo.isEmpty()) {
                item.setImagePath(service.saveImage(photo));
            }

            service.createItem(item, owner);

            redirectAttributes.addFlashAttribute(
                    "successMessage", "Your report has been saved!");

            return "redirect:/";

        } catch (Exception ex) {
            ex.printStackTrace();

            model.addAttribute(
                    "errorMessage",
                    "Report could not be saved: " + ex.getMessage());

            addFormAttributes(model, false);
            return "item-form";
        }
    }

    @PostMapping("/items/{id}/delete")
    public String deleteItem(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        UserAccount user = currentUser(authentication);

        if ("ADMIN".equals(user.getRole())) {
            service.adminDeleteItem(id);
        } else {
            service.deleteOwnItem(id, user.getId());
        }

        redirectAttributes.addFlashAttribute(
                "successMessage", "Report deleted.");

        return "redirect:/";
    }
}
