package com.autoqa.studio.identity;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/settings")
public class AppSettingsController {

    private final AppSettingsService appSettingsService;

    public AppSettingsController(AppSettingsService appSettingsService) {
        this.appSettingsService = appSettingsService;
    }

    @GetMapping("/status")
    public AppSettingsService.SettingsStatusResponse status() {
        return appSettingsService.getStatus();
    }

    @GetMapping
    public AppSettingsService.StudioSettingsResponse getSettings() {
        return appSettingsService.getSettings();
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public AppSettingsService.StudioSettingsResponse updateSettings(
            @Valid @RequestBody AppSettingsService.UpdateSettingsRequest request
    ) {
        return appSettingsService.updateSettings(request);
    }
}
