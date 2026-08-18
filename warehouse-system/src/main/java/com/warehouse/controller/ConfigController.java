package com.warehouse.controller;

import com.warehouse.service.SystemConfigService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/config")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SYSTEM_ADMIN')")
@Tag(name = "Config", description = "SYSTEM_ADMIN: system-wide settings")
public class ConfigController {

    private final SystemConfigService configService;

    @GetMapping("/scheduling-window")
    public int getWindow() {
        return configService.getSchedulingWindowDays();
    }

    @PutMapping("/scheduling-window")
    public int setWindow(@RequestParam int days) {
        return configService.setSchedulingWindowDays(days);
    }
}
