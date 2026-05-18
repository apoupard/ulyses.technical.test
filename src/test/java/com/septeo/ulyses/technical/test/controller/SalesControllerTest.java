package com.septeo.ulyses.technical.test.controller;

import com.septeo.ulyses.technical.test.entity.Sales;
import com.septeo.ulyses.technical.test.service.SalesService;
import com.septeo.ulyses.technical.test.dto.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HTTP-layer tests for {@link SalesController}.
 *
 * <p>Covers the README routes: paginated GET /api/sales (10 items per page,
 * optional page query parameter, first page by default), GET
 * /api/sales/brands/{brandId} and GET /api/sales/vehicles/{vehicleId}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SalesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SalesService salesService;

    @Test
    void getSalesDefaultsToPageOneWithTenItems() throws Exception {
        PageResponse<Sales> stub = PageResponse.of(List.of(new Sales()), 1, 10, 441);
        when(salesService.getSales(1, 10)).thenReturn(stub);

        mockMvc.perform(get("/api/sales"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.pageSize").value(10))
                .andExpect(jsonPath("$.totalElements").value(441));

        verify(salesService).getSales(1, 10);
    }

    @Test
    void getSalesUsesPageQueryParameter() throws Exception {
        PageResponse<Sales> stub = PageResponse.of(List.of(), 3, 10, 441);
        when(salesService.getSales(3, 10)).thenReturn(stub);

        mockMvc.perform(get("/api/sales").param("page", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(3));

        verify(salesService).getSales(3, 10);
    }

    @Test
    void getSalesByBrandRoute() throws Exception {
        when(salesService.getSalesByBrandId(2L)).thenReturn(List.of(new Sales(), new Sales()));

        mockMvc.perform(get("/api/sales/brands/{brandId}", 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        verify(salesService).getSalesByBrandId(2L);
    }

    @Test
    void getSalesByVehicleRoute() throws Exception {
        when(salesService.getSalesByVehicleId(7L)).thenReturn(List.of(new Sales()));

        mockMvc.perform(get("/api/sales/vehicles/{vehicleId}", 7))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(salesService).getSalesByVehicleId(7L);
    }

    @Test
    void bestSellingRouteIsPreferredOverVehicleIdPattern() throws Exception {
        when(salesService.getBestSellingVehicles(any(), any(), eq(5))).thenReturn(List.of());

        mockMvc.perform(get("/api/sales/vehicles/bestSelling"))
                .andExpect(status().isOk());

        verify(salesService).getBestSellingVehicles(any(), any(), eq(5));
    }
}
