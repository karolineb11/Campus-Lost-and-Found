
package com.campus.lostfound.controller;

import com.campus.lostfound.model.UserAccount;
import com.campus.lostfound.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {

    private final UserAccountRepository users;
    private final PasswordEncoder encoder;

    public AuthController(UserAccountRepository users,
                          PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/admin-login")
    public String adminLogin() {
        return "admin-login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("account", new RegistrationForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(
            @ModelAttribute("account") RegistrationForm form,
            BindingResult result,
            Model model) {

        if (form.getFullName() == null ||
                form.getFullName().isBlank()) {
            result.rejectValue(
                    "fullName", "required",
                    "Enter your full name.");
        }

        if (form.getEmail() == null ||
                !form.getEmail().matches(
                        "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            result.rejectValue(
                    "email", "invalid",
                    "Enter a valid email address.");
        }

        if (form.getPassword() == null ||
                form.getPassword().length() < 8) {
            result.rejectValue(
                    "password", "weak",
                    "Use at least 8 characters.");
        }

        if (form.getEmail() != null &&
                users.existsByEmailIgnoreCase(form.getEmail())) {
            result.rejectValue(
                    "email", "exists",
                    "An account with this email already exists.");
        }

        if (result.hasErrors()) {
            return "register";
        }

        UserAccount account = new UserAccount();

        account.setFullName(form.getFullName().trim());
        account.setEmail(form.getEmail().trim().toLowerCase());
        account.setPassword(encoder.encode(form.getPassword()));
        account.setRole("STUDENT");

        users.save(account);

        return "redirect:/login?registered";
    }

    public static class RegistrationForm {

        private String fullName;
        private String email;
        private String password;

        public String getFullName() {
            return fullName;
        }

        public void setFullName(String fullName) {
            this.fullName = fullName;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }
}
