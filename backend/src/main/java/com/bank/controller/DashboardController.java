package com.bank.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bank.dto.DashboardDtos;
import com.bank.security.UserPrincipal;
import com.bank.service.DashboardService;
import com.bank.util.ResponseStructure;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public ResponseEntity<ResponseStructure<DashboardDtos.DashboardSummaryResponse>> summary(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseStructure.ok("Dashboard summary fetched", dashboardService.summary(principal));
    }
}
