package com.fcastro.backend_kpis_management.services.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fcastro.backend_kpis_management.exceptions.BusinessException;
import com.fcastro.backend_kpis_management.model.dto.sale.SaleRequest;
import com.fcastro.backend_kpis_management.model.dto.sale.WeekSale;
import com.fcastro.backend_kpis_management.model.entities.Adviser;
import com.fcastro.backend_kpis_management.repositories.AdviserSalesReportRepository;
import com.fcastro.backend_kpis_management.services.AdviserService;
import com.fcastro.backend_kpis_management.services.MonthlySummaryService;
import com.fcastro.backend_kpis_management.services.SaleService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class SaleServiceImpl implements SaleService {

    private final AdviserService adviserService;
    private final MonthlySummaryService monthlySummaryService;
    private final AdviserSalesReportRepository salesReportRepository;

    @Override
    @Transactional
    public WeekSale processSale(Long storeId, SaleRequest request) {
        log.info("Procesando venta para el asesor {}", request.getAdviserId());

        // Valida tienda/estado antes que cualquier otra regla (403/400 prevalecen)
        Adviser adviser = adviserService.requireEditable(storeId, request.getAdviserId());

        // B3: el CSV reemplaza las ventas del mes; una venta manual ahí se perdería al re-subirlo
        if (salesReportRepository.existsByAdviserStoreIdAndYearAndMonth(storeId, request.getSaleDate().getYear(), request.getSaleDate().getMonthValue())) {
            throw new BusinessException("Este mes ya tiene reporte CSV; las ventas se cargan desde el archivo");
        }

        // Procesar venta semanal
        WeekSale weeklySale = adviserService.addSale(storeId, request);
        
        // Procesar venta mensual
        monthlySummaryService.addSaleToMonthlySummary(
            adviser,
            request.getSaleDate(),
            request.getAmount()
        );
        
        log.info("Venta procesada exitosamente desde el servicio 'SaleService' para el asesor {}", request.getAdviserId());
        return weeklySale;
    }
} 