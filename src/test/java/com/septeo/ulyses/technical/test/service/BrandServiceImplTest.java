package com.septeo.ulyses.technical.test.service;

import com.septeo.ulyses.technical.test.entity.Brand;
import com.septeo.ulyses.technical.test.repository.BrandRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies the caching behaviour mandated by the README:
 * <ul>
 *   <li>repeat reads within TTL must not hit the repository;</li>
 *   <li>cache must be invalidated after a save or delete;</li>
 *   <li>cache is concurrency-safe: the supplier runs once even when many
 *       threads observe the same miss simultaneously.</li>
 * </ul>
 */
@SpringBootTest
class BrandServiceImplTest {

    @Autowired
    private BrandService service;

    @Autowired
    private CacheManager cacheManager;

    @MockitoBean
    private BrandRepository repository;

    @BeforeEach
    void clearCaches() {
        cacheManager.getCacheNames().forEach(name -> {
            var cache = cacheManager.getCache(name);
            if (cache != null) cache.clear();
        });
    }

    @Test
    void getAllBrandsHitsRepositoryOnceWithinTtl() {
        when(repository.findAll()).thenReturn(List.of(brand(1L, "A")));

        service.getAllBrands();
        service.getAllBrands();
        service.getAllBrands();

        verify(repository, times(1)).findAll();
    }

    @Test
    void getBrandByIdHitsRepositoryOnceWithinTtl() {
        when(repository.findById(7L)).thenReturn(Optional.of(brand(7L, "X")));

        service.getBrandById(7L);
        service.getBrandById(7L);

        verify(repository, times(1)).findById(7L);
    }

    @Test
    void differentIdsAreCachedIndependently() {
        when(repository.findById(1L)).thenReturn(Optional.of(brand(1L, "A")));
        when(repository.findById(2L)).thenReturn(Optional.of(brand(2L, "B")));

        service.getBrandById(1L);
        service.getBrandById(2L);
        service.getBrandById(1L);
        service.getBrandById(2L);

        verify(repository, times(1)).findById(1L);
        verify(repository, times(1)).findById(2L);
    }

    @Test
    void missingBrandIsCachedAsEmptyOptional() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThat(service.getBrandById(404L)).isEmpty();
        assertThat(service.getBrandById(404L)).isEmpty();

        verify(repository, times(1)).findById(404L);
    }

    @Test
    void saveInvalidatesListAndPerIdCaches() {
        Brand existing = brand(7L, "Old");
        when(repository.findAll()).thenReturn(List.of(existing));
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        service.getAllBrands();
        service.getBrandById(7L);
        service.saveBrand(existing);
        service.getAllBrands();
        service.getBrandById(7L);

        verify(repository, times(2)).findAll();
        verify(repository, times(2)).findById(7L);
    }

    @Test
    void deleteInvalidatesListAndPerIdCaches() {
        Brand existing = brand(7L, "Old");
        when(repository.findAll()).thenReturn(List.of(existing));
        when(repository.findById(7L)).thenReturn(Optional.of(existing));

        service.getAllBrands();
        service.getBrandById(7L);
        service.deleteBrand(7L);
        service.getAllBrands();
        service.getBrandById(7L);

        verify(repository, times(2)).findAll();
        verify(repository, times(2)).findById(7L);
    }

    @Test
    void concurrentMissesOnSameKeyCallSupplierOnce() throws Exception {
        when(repository.findById(42L)).thenAnswer(invocation -> {
            Thread.sleep(20);
            return Optional.of(brand(42L, "Concurrent"));
        });

        int threads = 32;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {

            for (int i = 0; i < threads; i++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        service.getBrandById(42L);
                    } catch (InterruptedException ignored) {
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            assertThat(done.await(5, TimeUnit.SECONDS)).isTrue();
            pool.shutdownNow();
        }

        verify(repository, times(1)).findById(42L);
    }

    private static Brand brand(Long id, String name) {
        Brand b = new Brand();
        b.setId(id);
        b.setName(name);
        return b;
    }
}
