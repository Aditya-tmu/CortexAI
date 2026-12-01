package ai.cortex.backend.controller;

import ai.cortex.backend.dto.DashboardResponse;
import ai.cortex.backend.security.SecurityUtils;
import ai.cortex.backend.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ResponseEntity<DashboardResponse> getDashboard() {
        UUID userId = SecurityUtils.currentUserId();
        return ResponseEntity.ok(dashboardService.getDashboard(userId));
    }
}
