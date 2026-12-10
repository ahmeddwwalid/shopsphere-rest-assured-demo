package com.shop.ecommerce.controller;

import com.shop.ecommerce.config.DataSeeder;
import com.shop.ecommerce.dto.MessageResponse;
import com.shop.ecommerce.exception.ForbiddenException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@Tag(name = "7. Test Support")
public class TestSupportController {
    private final DataSeeder seeder;
    private final boolean resetEnabled;
    private final boolean defectInjected;

    public TestSupportController(DataSeeder seeder,
                                 @Value("${app.testing.reset-enabled:false}") boolean resetEnabled,
                                 @Value("${app.demo.inject-boundary-defect:false}") boolean defectInjected) {
        this.seeder = seeder;
        this.resetEnabled = resetEnabled;
        this.defectInjected = defectInjected;
    }

    @GetMapping("/api/health")
    @Operation(summary = "Health check (200)")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "boundaryDefectInjected", defectInjected);
    }

    @PostMapping("/api/test/reset")
    @Operation(summary = "Wipe the database and reload the sample data with ids starting at 1 (200, 403 when disabled)")
    public MessageResponse reset() {
        if (!resetEnabled) throw new ForbiddenException("Test data reset is disabled (app.testing.reset-enabled=false)");
        seeder.reset();
        return new MessageResponse("Test data has been reset");
    }
}
