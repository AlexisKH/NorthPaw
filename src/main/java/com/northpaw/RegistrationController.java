package com.northpaw;

import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.crypto.password.PasswordEncoder;

@Controller
public class RegistrationController {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationController(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/register")
    public String showRegistration(Model model) {
        model.addAttribute("registrationForm", new RegistrationForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registrationForm") RegistrationForm form,
            BindingResult result) {
        // ignore case so nobody can register "Admin" to pose as "admin"
        if (form.getUsername() != null && userRepository.existsByUsernameIgnoreCase(form.getUsername()))
            result.rejectValue("username", "duplicate", "That username is already taken.");
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword()))
            result.rejectValue("confirmPassword", "mismatch", "Passwords do not match.");
        if (result.hasErrors())
            return "register";

        AppUser user = new AppUser();
        user.setUsername(form.getUsername());
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setRole("CUSTOMER");
        userRepository.save(user);
        return "redirect:/login?registered";
    }
}
