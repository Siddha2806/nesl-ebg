package com.msedcl.nesl.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Web UI Controller
 * 
 * @author Amit Sonawane
 * @date 18-Feb-2026
 */
@Controller
public class WebController {

    /**
     * Login page
     */
    @GetMapping("/login")
    public String login(@RequestParam(required = false) String error,
                       @RequestParam(required = false) String logout,
                       Model model) {
        
        if (error != null) {
            model.addAttribute("error", "Invalid username or password");
        }
        
        if (logout != null) {
            model.addAttribute("message", "You have been logged out successfully");
        }
        
        return "login";
    }

    /**
     * Search page (after login)
     */
    @GetMapping("/search")
    public String search(Model model) {
        model.addAttribute("pageTitle", "NeSL eBG Search");
        return "search";
    }

    /**
     * Home page redirect
     */
    @GetMapping("/")
    public String home() {
        return "redirect:/search";
    }
}