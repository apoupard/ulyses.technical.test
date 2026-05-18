package com.septeo.ulyses.technical.test.controller;

import com.septeo.ulyses.technical.test.dto.VehicleSalesCount;
import com.septeo.ulyses.technical.test.entity.Sales;
import com.septeo.ulyses.technical.test.service.SalesService;
import com.septeo.ulyses.technical.test.dto.PageResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * REST controller for Sales operations.
 */
@RestController
@RequestMapping("/api/sales")
public class SalesController {

    private static final String PAGE = "1";
    private static final int PAGE_SIZE = 10;
    private static final int BEST_SELLING_LIMIT = 5;

    @Autowired
    private SalesService salesService;

    @GetMapping
    public ResponseEntity<PageResponse<Sales>> getSales(
            @RequestParam(name = "page", required = false, defaultValue = PAGE) int page) {
        return ResponseEntity.ok(salesService.getSales(page, PAGE_SIZE));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Sales> getSalesById(@PathVariable Long id) {
        return salesService.getSalesById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/brands/{brandId}")
    public ResponseEntity<List<Sales>> getSalesByBrand(@PathVariable Long brandId) {
        return ResponseEntity.ok(salesService.getSalesByBrandId(brandId));
    }

    @GetMapping("/vehicles/{vehicleId}")
    public ResponseEntity<List<Sales>> getSalesByVehicle(@PathVariable Long vehicleId) {
        return ResponseEntity.ok(salesService.getSalesByVehicleId(vehicleId));
    }

    @GetMapping("/vehicles/bestSelling")
    public ResponseEntity<List<VehicleSalesCount>> getBestSellingVehicles(
            @RequestParam(name = "startDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "endDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(
                salesService.getBestSellingVehicles(startDate, endDate, BEST_SELLING_LIMIT));
    }
}
