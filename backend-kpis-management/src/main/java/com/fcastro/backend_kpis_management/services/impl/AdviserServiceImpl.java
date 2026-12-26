package com.fcastro.backend_kpis_management.services.impl;

import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.List;
import java.util.Map;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

import com.fcastro.backend_kpis_management.exceptions.AdviserNotFoundException;
import com.fcastro.backend_kpis_management.exceptions.BusinessException;
import com.fcastro.backend_kpis_management.mapper.AdviserMapper;
import com.fcastro.backend_kpis_management.model.dto.adviser.AdviserRequest;
import com.fcastro.backend_kpis_management.model.dto.adviser.AdviserResponse;
import com.fcastro.backend_kpis_management.model.dto.sale.SaleRequest;
import com.fcastro.backend_kpis_management.model.dto.sale.WeekSale;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.model.entities.Goal;
import com.fcastro.backend_kpis_management.model.entities.Sale;
import com.fcastro.backend_kpis_management.model.enums.AdviserStatus;
import com.fcastro.backend_kpis_management.model.enums.TeamRole;
import com.fcastro.backend_kpis_management.repositories.AdviserRepository;
import com.fcastro.backend_kpis_management.repositories.BudgetTemplateRepository;
import com.fcastro.backend_kpis_management.repositories.GoalRepository;
import com.fcastro.backend_kpis_management.repositories.MonthlySummaryRepository;
import com.fcastro.backend_kpis_management.repositories.SaleRepository;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.services.AdviserService;
import com.fcastro.backend_kpis_management.services.BudgetTemplateService;
import com.fcastro.backend_kpis_management.services.CommissionService;
import com.fcastro.backend_kpis_management.services.SalesCalculator;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RequiredArgsConstructor
@Service
@Transactional
public class AdviserServiceImpl implements AdviserService {

    private static final String ADVISER_NOT_FOUND = "Asesor no encontrado";
    private static final Logger log = LoggerFactory.getLogger(AdviserServiceImpl.class);

    private final SaleRepository saleRepository;
    private final AdviserRepository adviserRepository;
    private final SalesCalculator salesCalculator;
    private final GoalRepository goalRepository;
    private final BudgetTemplateRepository budgetTemplateRepository;
    private final BudgetTemplateService budgetTemplateService;
    private final EntityManager entityManager;
    private final AdviserMapper adviserMapper;
    private final CommissionService commissionService;
    private final MonthlySummaryRepository monthlySummaryRepository;
    private final StoreRepository storeRepository;

    @Override
    public List<AdviserResponse> getAdvisers(Long storeId, LocalDate cutoffDate, boolean sellingOnly) {
        log.info("Obteniendo lista de asesores");
        List<Adviser> advisers = sellingOnly
                ? adviserRepository.findActiveSellingByStore(storeId, TeamRole.NON_SELLING)
                : adviserRepository.findVisibleByStore(storeId);
        List<AdviserResponse> responses = adviserMapper.toResponseList(advisers);
        enrichGoal(storeId, responses, cutoffDate);
        enrichSales(storeId, responses, cutoffDate);
        enrichCommission(storeId, responses, cutoffDate);
        return responses;
    }

    @Override
    public AdviserResponse getAdviserById(Long storeId, Long id) {
        Adviser adviser = adviserRepository.findByIdWithMonthlySummaries(id)
            .orElseThrow(() -> new AdviserNotFoundException(ADVISER_NOT_FOUND));
        checkStore(adviser, storeId);
        if (adviser.getStatus() == AdviserStatus.DELETED) throw new AdviserNotFoundException(ADVISER_NOT_FOUND);
        AdviserResponse response = adviserMapper.tResponse(adviser);
        LocalDate yesterday = LocalDate.now().minusDays(1);
        enrichGoal(storeId, response, yesterday);
        enrichCommission(storeId, response, yesterday);
        return response;
    }

    @Override
    public List<Double> getMonthlyCommissions(Long storeId, Long adviserId, int year) {
        Adviser adviser = adviserRepository.findByIdWithMonthlySummaries(adviserId)
                .orElseThrow(() -> new AdviserNotFoundException(ADVISER_NOT_FOUND));
        checkStore(adviser, storeId);
        return commissionService.computeMonthlyCommissionsForAdviser(storeId, adviser, year);
    }

    @Override
    public AdviserResponse create(Long storeId, AdviserRequest adviser) {
        log.info("Creando nuevo asesor: {} {}", adviser.getName(), adviser.getLastName());
        Adviser entity = adviserMapper.toEntity(adviser);
        entity.setStore(storeRepository.getReferenceById(storeId));
        Adviser newAdviser = adviserRepository.save(entity);
        createGoalIfPresent(adviser, newAdviser);
        return buildEnrichedResponse(storeId, newAdviser.getId());
    }

    @Override
    public AdviserResponse update(Long storeId, Long id, AdviserRequest adviser) {
        log.info("Actualizando asesor con ID: {}", id);
        Adviser entity = requireEditable(storeId, id);

        entity.setName(adviser.getName());
        entity.setLastname(adviser.getLastName());
        entity.setStatus(AdviserStatus.fromActive(adviser.getActive()));
        entity.setUpt(adviser.getUpt());
        if (adviser.getTeamRole() != null) entity.setTeamRole(adviser.getTeamRole());
        entity.setRestDay(adviser.getRestDay());

        AdviserResponse response = adviserMapper.tResponse(adviserRepository.save(entity));
        LocalDate yesterday = LocalDate.now().minusDays(1);
        enrichGoal(storeId, response, yesterday);
        enrichCommission(storeId, response, yesterday);
        return response;
    }

    @Override
    public void delete(Long storeId, Long id) {
        log.info("Eliminando asesor con ID: {}", id);
        // Borrado lógico (spec §5): conserva ventas e historial; el asesor deja de listarse.
        requireEditable(storeId, id).setStatus(AdviserStatus.DELETED);
    }

    @Override
    public Adviser requireEditable(Long storeId, Long adviserId) {
        Adviser adviser = adviserRepository.findById(adviserId)
                .orElseThrow(() -> new AdviserNotFoundException(ADVISER_NOT_FOUND));
        checkStore(adviser, storeId);
        if (adviser.getStatus() == AdviserStatus.DELETED) throw new BusinessException("El asesor está eliminado");
        return adviser;
    }

    @Override
    public Adviser requireReadable(Long storeId, Long adviserId) {
        Adviser adviser = adviserRepository.findById(adviserId)
                .orElseThrow(() -> new AdviserNotFoundException(ADVISER_NOT_FOUND));
        checkStore(adviser, storeId);
        if (adviser.getStatus() == AdviserStatus.DELETED) throw new AdviserNotFoundException(ADVISER_NOT_FOUND);
        return adviser;
    }

    private static void checkStore(Adviser adviser, Long storeId) {
        if (!adviser.getStore().getId().equals(storeId)) {
            throw new AccessDeniedException("El asesor pertenece a otra tienda");
        }
    }

    @Override
    public WeekSale addSale(Long storeId, SaleRequest request) {
        log.info("Agregando venta para asesor ID: {} - Monto: {}", request.getAdviserId(), request.getAmount());

        Adviser adviser = requireEditable(storeId, request.getAdviserId());

        Sale sale = new Sale();
        sale.setAdviser(adviser);
        sale.setAmount(request.getAmount());
        sale.setSaleDate(request.getSaleDate());
        saleRepository.save(sale);

        Double weekTotal = salesCalculator.calculateWeeklySales(adviser, request.getSaleDate());
        int weekNumber = request.getSaleDate().get(WeekFields.ISO.weekBasedYear());
        return new WeekSale(weekNumber, weekTotal);
    }

    // ─── Private helpers ─────────────────────────────────────────────────────────

    private void createGoalIfPresent(AdviserRequest request, Adviser adviser) {
        if (request.getGoalValue() == null || request.getGoalValue() <= 0) return;
        Goal goal = new Goal();
        goal.setGoalValue(request.getGoalValue());
        goal.setAdviser(adviser);
        goal.setYear(LocalDate.now().getYear());
        goal.setMonth(LocalDate.now().getMonthValue());
        goalRepository.saveAndFlush(goal);
    }

    private AdviserResponse buildEnrichedResponse(Long storeId, Long adviserId) {
        entityManager.flush();
        entityManager.clear();
        Adviser adviser = adviserRepository.findByIdWithGoals(adviserId)
            .orElseThrow(() -> new AdviserNotFoundException(ADVISER_NOT_FOUND));
        AdviserResponse response = adviserMapper.tResponse(adviser);
        LocalDate yesterday = LocalDate.now().minusDays(1);
        enrichGoal(storeId, response, yesterday);
        enrichCommission(storeId, response, yesterday);
        return response;
    }

    private void enrichSales(Long storeId, List<AdviserResponse> responses, LocalDate cutoffDate) {
        if (responses == null || responses.isEmpty()) return;
        int year  = cutoffDate.getYear();
        int month = cutoffDate.getMonthValue();
        Map<Long, Double> salesByAdviser = monthlySummaryRepository.findByStoreAndYearAndMonth(storeId, year, month)
                .stream()
                .collect(java.util.stream.Collectors.toMap(
                        s -> s.getAdviser().getId(),
                        s -> s.getTotalSales() != null ? s.getTotalSales() : 0.0
                ));
        responses.forEach(r -> r.setCurrentMonthSales(salesByAdviser.getOrDefault(r.getId(), 0.0)));
    }

    private void enrichGoal(Long storeId, AdviserResponse response, LocalDate cutoffDate) {
        enrichGoal(storeId, List.of(response), cutoffDate);
    }

    private void enrichGoal(Long storeId, List<AdviserResponse> responses, LocalDate cutoffDate) {
        if (responses == null || responses.isEmpty()) return;
        int year  = cutoffDate.getYear();
        int month = cutoffDate.getMonthValue();
        if (!budgetTemplateRepository.existsByStoreIdAndYearAndMonth(storeId, year, month)) return;
        List<Long> ids = responses.stream().map(AdviserResponse::getId).toList();
        Map<Long, Double> goalsUpToDate = budgetTemplateService
                .calculateGoalsUpToDatePerAdviser(storeId, year, month, cutoffDate, ids);
        Map<Long, Double> fullMonthGoals = budgetTemplateService
                .calculateFullMonthGoalsPerAdviser(storeId, year, month, ids);
        responses.forEach(r -> {
            r.setGoalValue(goalsUpToDate.getOrDefault(r.getId(), 0.0));
            r.setFullMonthGoal(fullMonthGoals.getOrDefault(r.getId(), 0.0));
        });
    }

    private void enrichCommission(Long storeId, AdviserResponse response, LocalDate cutoffDate) {
        enrichCommission(storeId, List.of(response), cutoffDate);
    }

    private void enrichCommission(Long storeId, List<AdviserResponse> responses, LocalDate cutoffDate) {
        if (responses == null || responses.isEmpty()) return;
        double ach  = commissionService.computeStoreGoalAchievementPercent(storeId, cutoffDate.getYear(), cutoffDate.getMonthValue(), cutoffDate);
        double rate = commissionService.computeEffectiveCommissionRatePercent(storeId, ach);
        for (AdviserResponse r : responses) {
            double sales = r.getCurrentMonthSales() != null ? r.getCurrentMonthSales() : 0.0;
            r.setCommission(commissionService.computeCommission(storeId, sales, ach));
            r.setCommissionRatePercent(rate);
        }
    }
}
