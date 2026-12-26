package com.fcastro.backend_kpis_management.services;

import com.fcastro.backend_kpis_management.model.dto.budget.BudgetTemplateResponse;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface BudgetTemplateService {

    BudgetTemplateResponse upload(Long storeId, InputStream excelFile, int year, int month);

    BudgetTemplateResponse getByYearAndMonth(Long storeId, int year, int month);

    BudgetTemplateResponse updateAdviserCount(Long storeId, int year, int month, LocalDate date, int adviserCount);

    void resetManualOverride(Long storeId, int year, int month, LocalDate date);

    double calculatePafUpToDate(Long storeId, int year, int month, LocalDate cutoffDate);

    Map<Long, Double> calculateGoalsUpToDatePerAdviser(Long storeId, int year, int month, LocalDate cutoffDate, List<Long> adviserIds);

    Map<Long, Double> calculateFullMonthGoalsPerAdviser(Long storeId, int year, int month, List<Long> adviserIds);

    BudgetTemplateResponse toggleAdviserExclusion(Long storeId, int year, int month, LocalDate date, Long adviserId);
}
