package com.fcastro.backend_kpis_management.controllers;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fcastro.backend_kpis_management.model.dto.goal.GoalRequest;
import com.fcastro.backend_kpis_management.services.GoalService;

import com.fcastro.backend_kpis_management.security.CurrentStore;
import com.fcastro.backend_kpis_management.security.StoreAccessService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;


@RestController
@RequestMapping("/api/goals")
@RequiredArgsConstructor
public class GoalController {
    
    private final GoalService goalService;
    private final StoreAccessService storeAccess;

    @PutMapping("/{adviserId}")
    public ResponseEntity<?> updateGoal(@AuthenticationPrincipal UserDetailsImpl user, @CurrentStore Long storeId,
            @PathVariable Long adviserId, @RequestBody GoalRequest request) {
        storeAccess.requireWrite(user, storeId);
        goalService.updateGoal(storeId, adviserId, request.getGoal(), request.getYear(), request.getMonth());
        return ResponseEntity.ok().build();
    }

    @PutMapping("/all")
    public ResponseEntity<?> updateGoalsForAllActiveAdvisers(@AuthenticationPrincipal UserDetailsImpl user,
            @CurrentStore Long storeId, @RequestBody GoalRequest request) {
        storeAccess.requireWrite(user, storeId);
        goalService.updateGoalsForAllActiveAdvisers(storeId, request.getGoal(), request.getYear(), request.getMonth());
        return ResponseEntity.ok().build();
    }
}
