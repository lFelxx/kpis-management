package com.fcastro.backend_kpis_management.controllers;

import com.fcastro.backend_kpis_management.model.dto.schedule.GenerationRuleRequest;
import com.fcastro.backend_kpis_management.model.dto.schedule.GenerationRuleResponse;
import com.fcastro.backend_kpis_management.model.entities.GenerationRule;
import com.fcastro.backend_kpis_management.model.entities.ShiftTemplate;
import com.fcastro.backend_kpis_management.repositories.GenerationRuleRepository;
import com.fcastro.backend_kpis_management.security.CurrentStore;
import com.fcastro.backend_kpis_management.security.StoreAccessService;
import com.fcastro.backend_kpis_management.services.ShiftTemplateService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/generation-rules")
@RequiredArgsConstructor
public class GenerationRuleController {

    private final GenerationRuleRepository ruleRepo;
    private final ShiftTemplateService templateService;
    private final StoreAccessService storeAccess;

    @GetMapping
    public ResponseEntity<List<GenerationRuleResponse>> getAll(@AuthenticationPrincipal UserDetailsImpl user,
                                                         @CurrentStore Long storeId) {
        storeAccess.requireStore(user, storeId);
        return ResponseEntity.ok(
            ruleRepo.findByShiftTemplateStoreIdOrderBySortOrderAscIdAsc(storeId)
                    .stream().map(this::toResponse).toList()
        );
    }

    @PostMapping
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<GenerationRuleResponse> create(@AuthenticationPrincipal UserDetailsImpl user, @CurrentStore Long storeId,
                                                          @RequestBody GenerationRuleRequest req) {
        storeAccess.requireWrite(user, storeId);
        ShiftTemplate template = templateService.requireTemplate(storeId, req.getShiftTemplateId());

        GenerationRule rule = new GenerationRule();
        rule.setShiftTemplate(template);
        rule.setAdvisersPerDay(req.getAdvisersPerDay() != null ? req.getAdvisersPerDay() : 1);
        rule.setAuxiliariesPerDay(req.getAuxiliariesPerDay() != null ? req.getAuxiliariesPerDay() : 0);
        rule.setSortOrder(req.getSortOrder() != null ? req.getSortOrder() : 0);

        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(ruleRepo.save(rule)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<GenerationRuleResponse> update(@AuthenticationPrincipal UserDetailsImpl user, @CurrentStore Long storeId,
                                                          @PathVariable Long id,
                                                          @RequestBody GenerationRuleRequest req) {
        storeAccess.requireWrite(user, storeId);
        GenerationRule rule = requireRule(storeId, id);
        if (req.getShiftTemplateId() != null) {
            ShiftTemplate template = templateService.requireTemplate(storeId, req.getShiftTemplateId());
            rule.setShiftTemplate(template);
        }
        if (req.getAdvisersPerDay() != null) rule.setAdvisersPerDay(req.getAdvisersPerDay());
        if (req.getAuxiliariesPerDay() != null) rule.setAuxiliariesPerDay(req.getAuxiliariesPerDay());
        if (req.getSortOrder() != null) rule.setSortOrder(req.getSortOrder());

        return ResponseEntity.ok(toResponse(ruleRepo.save(rule)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('DATA_WRITE')")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserDetailsImpl user,
                                       @CurrentStore Long storeId, @PathVariable Long id) {
        storeAccess.requireWrite(user, storeId);
        ruleRepo.delete(requireRule(storeId, id));
        return ResponseEntity.noContent().build();
    }

    private GenerationRule requireRule(Long storeId, Long id) {
        GenerationRule rule = ruleRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Regla no encontrada"));
        if (!rule.getShiftTemplate().getStore().getId().equals(storeId)) {
            throw new AccessDeniedException("La regla pertenece a otra tienda");
        }
        return rule;
    }

    private GenerationRuleResponse toResponse(GenerationRule r) {
        ShiftTemplate t = r.getShiftTemplate();
        return GenerationRuleResponse.builder()
                .id(r.getId())
                .shiftTemplateId(t.getId())
                .shiftTemplateName(t.getName())
                .shiftTemplateColor(t.getColor())
                .startTime(t.getStartTime())
                .endTime(t.getEndTime())
                .advisersPerDay(r.getAdvisersPerDay())
                .auxiliariesPerDay(r.getAuxiliariesPerDay())
                .sortOrder(r.getSortOrder())
                .build();
    }
}
