package com.fcastro.backend_kpis_management.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fcastro.backend_kpis_management.model.entities.WeeklyTopProduct;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.WeeklyTopProductRepository;
import com.fcastro.backend_kpis_management.services.impl.WeeklyTopProductServiceImpl;
import com.fcastro.backend_kpis_management.util.SalesCsvParser.CsvRow;

@ExtendWith(MockitoExtension.class)
class WeeklyTopProductServiceImplTest {

    @Mock WeeklyTopProductRepository repository;
    @Mock StoreRepository storeRepository;
    @Spy Clock clock = Clock.systemDefaultZone();
    @InjectMocks WeeklyTopProductServiceImpl service;

    private static final LocalDate TODAY = LocalDate.now();

    @Test
    void productoTop_descuentaLasDevoluciones() {
        when(repository.findByStoreIdAndYearAndWeekNumber(anyLong(), anyInt(), anyInt())).thenReturn(Optional.empty());

        service.storeCurrentWeekTop(1L, List.of(
                sale("A", 3), creditNote("A", -3),
                sale("B", 2)));

        ArgumentCaptor<WeeklyTopProduct> saved = ArgumentCaptor.forClass(WeeklyTopProduct.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getSku()).isEqualTo("B");
        assertThat(saved.getValue().getQty()).isEqualTo(2);
    }

    @Test
    void semanaSoloConDevoluciones_noGuardaProductoTop() {
        service.storeCurrentWeekTop(1L, List.of(creditNote("A", -1)));
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    private static CsvRow sale(String sku, int qty) {
        return new CsvRow("F", TODAY, sku, qty, 100, 119, "V", false);
    }

    private static CsvRow creditNote(String sku, int qty) {
        return new CsvRow("NC", TODAY, sku, qty, -100, -119, "V", true);
    }
}
