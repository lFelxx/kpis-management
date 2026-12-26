package com.fcastro.backend_kpis_management.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GrowthTest {

    @Test
    void sinBaseNiVenta_esCero() {
        assertThat(Growth.percent(0, 0)).isZero();
    }

    @Test
    void sinBaseConVenta_es100() {
        assertThat(Growth.percent(0, 5)).isEqualTo(100.0);
    }

    @Test
    void conBase_esVariacionPorcentual() {
        assertThat(Growth.percent(10, 15)).isEqualTo(50.0);
    }
}
