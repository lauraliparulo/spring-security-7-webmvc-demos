package de.demo.controller;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import de.demo.totp.GoogleTOTPService;

@Controller
public class QRRegistrationController {

    private final GoogleTOTPService totpService;
    private final Map<String, String> secrets = new ConcurrentHashMap<>();

    public QRRegistrationController(GoogleTOTPService totpService) {
        this.totpService = totpService;
    }

    @GetMapping("/register")
    public String register() {
        return "register";
    }

    @PostMapping("/register")
    public String registerSubmit(@RequestParam String username) {

        String secret = totpService.generateSecret(username);
        secrets.put(username, secret);

        return "redirect:/qr?username=" + username;
    }

    @GetMapping("/qr")
    public String qr(@RequestParam String username, Model model) {

        String secret = secrets.get(username);
        String qr = totpService.qr(secret, username);

        model.addAttribute("qr", qr);
        model.addAttribute("secret", secret);

        return "qr";
    }
}
