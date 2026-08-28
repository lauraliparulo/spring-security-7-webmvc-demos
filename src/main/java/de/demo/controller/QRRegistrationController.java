package de.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.security.crypto.password.PasswordEncoder;

import de.demo.entity.user.UserAccount;
import de.demo.repo.UserAccountRepository;
import de.demo.totp.GoogleTOTPService;

@Controller
public class QRRegistrationController {

    private final GoogleTOTPService totpService;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    public QRRegistrationController(GoogleTOTPService totpService, UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder) {
        this.totpService = totpService;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/register")
    public String register() {
        return "register";
    }

    @PostMapping("/register")
    public String registerSubmit(@RequestParam String username, @RequestParam String password) {
        if (userAccountRepository.findByUsername(username).isPresent()) {
            return "redirect:/register?error=duplicate";
        }

        userAccountRepository.save(new UserAccount(username, passwordEncoder.encode(password), "ROLE_USER"));
        totpService.generateSecret(username);
        return "redirect:/qr?username=" + username;
    }

    @GetMapping("/qr")
    public String qr(@RequestParam String username, Model model) {

        String secret = totpService.getSecret(username);
        if (secret == null) {
            return "redirect:/register";
        }
        String qr = totpService.qr(secret, username);

        model.addAttribute("qr", qr);
        model.addAttribute("secret", secret);

        return "qr";
    }
}
