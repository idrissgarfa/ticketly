package com.app.ticketly.booking.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProfileController {

    // shows who is authenticated and the roles extracted from the JWT
    @GetMapping("/profile")
    public Authentication profile(Authentication authentication) {
        return authentication;
    }
}
