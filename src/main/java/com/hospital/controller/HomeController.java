package com.hospital.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/home")
    public String home() {
        // ✅ This will correctly load: templates/Home/Home.html
        return "Home/Home";
    }
}
