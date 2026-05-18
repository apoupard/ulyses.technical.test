package com.septeo.ulyses.technical.test.service;

import com.septeo.ulyses.technical.test.entity.Sales;
import com.septeo.ulyses.technical.test.repository.SalesRepository;
import com.septeo.ulyses.technical.test.dto.PageResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the pagination math in {@link SalesServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
class SalesServiceImplTest {

    @Mock
    private SalesRepository salesRepository;

    @InjectMocks
    private SalesServiceImpl service;

    private List<Sales> firstTen;

    @BeforeEach
    void setUp() {
        firstTen = IntStream.range(0, 10).mapToObj(i -> new Sales()).toList();
    }

    @Test
    void defaultPageIsOneWithTenItemsPerPage() {
        when(salesRepository.count()).thenReturn(441L);
        when(salesRepository.findAll(0, 10)).thenReturn(firstTen);

        PageResponse<Sales> page = service.getSales(1, 10);

        assertThat(page.page()).isEqualTo(1);
        assertThat(page.pageSize()).isEqualTo(10);
        assertThat(page.content()).hasSize(10);
        assertThat(page.totalElements()).isEqualTo(441);
        verify(salesRepository).findAll(0, 10);
    }

    @Test
    void pageTwoUsesOffsetTen() {
        when(salesRepository.count()).thenReturn(441L);
        when(salesRepository.findAll(10, 10)).thenReturn(firstTen);

        PageResponse<Sales> page = service.getSales(2, 10);

        assertThat(page.page()).isEqualTo(2);
        verify(salesRepository).findAll(10, 10);
    }

    @Test
    void pageNumberBelowOneIsClampedToOne() {
        when(salesRepository.count()).thenReturn(441L);
        when(salesRepository.findAll(0, 10)).thenReturn(firstTen);

        PageResponse<Sales> page = service.getSales(0, 10);

        assertThat(page.page()).isEqualTo(1);
        verify(salesRepository).findAll(0, 10);
    }

    @Test
    void pageBeyondLastReturnsEmptyWithoutHittingRepository() {
        when(salesRepository.count()).thenReturn(441L);

        PageResponse<Sales> page = service.getSales(9999, 10);

        assertThat(page.content()).isEmpty();
        assertThat(page.page()).isEqualTo(9999);
        assertThat(page.totalElements()).isEqualTo(441);
        verify(salesRepository, never()).findAll(anyInt(), anyInt());
    }

    @Test
    void invalidPageSizeRejected() {
        assertThatThrownBy(() -> service.getSales(1, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void byBrandDelegatesToRepository() {
        when(salesRepository.findByBrandId(7L)).thenReturn(firstTen);
        assertThat(service.getSalesByBrandId(7L)).hasSize(10);
        verify(salesRepository, times(1)).findByBrandId(7L);
    }

    @Test
    void byVehicleDelegatesToRepository() {
        when(salesRepository.findByVehicleId(3L)).thenReturn(firstTen);
        assertThat(service.getSalesByVehicleId(3L)).hasSize(10);
        verify(salesRepository, times(1)).findByVehicleId(3L);
    }
}
