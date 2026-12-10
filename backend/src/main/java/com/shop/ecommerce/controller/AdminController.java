package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.StatsResponse;
import com.shop.ecommerce.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "6. Admin")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) { this.adminService = adminService; }

    @GetMapping("/stats")
    @Operation(summary = "Dashboard numbers - ADMIN (200, 401, 403)")
    public StatsResponse stats() {
        return adminService.stats();
    }
}
