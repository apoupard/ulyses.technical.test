package com.septeo.ulyses.technical.test.config;

import com.septeo.ulyses.technical.test.entity.Brand;
import com.septeo.ulyses.technical.test.entity.Vehicle;
import com.septeo.ulyses.technical.test.repository.BrandRepository;
import com.septeo.ulyses.technical.test.repository.SalesRepository;
import com.septeo.ulyses.technical.test.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * README rules:
 * - every GET endpoint must remain public (no authentication required);
 * - every POST/PUT/DELETE must require authentication and authorization.
 */
@SpringBootTest
class SecurityConfigTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private BrandRepository brandRepository;

    @MockitoBean
    private VehicleRepository vehicleRepository;

    @MockitoBean
    private SalesRepository salesRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        when(brandRepository.findAll()).thenReturn(List.of());
        when(brandRepository.findById(any())).thenReturn(Optional.of(new Brand()));
        when(brandRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(vehicleRepository.findAll()).thenReturn(List.of());
        when(vehicleRepository.findById(any())).thenReturn(Optional.of(new Vehicle()));
        when(salesRepository.findAll()).thenReturn(List.of());
    }

    @Test
    void getBrandsIsPublic() throws Exception {
        mockMvc.perform(get("/api/brands")).andExpect(status().isOk());
    }

    @Test
    void getVehiclesIsPublic() throws Exception {
        mockMvc.perform(get("/api/vehicles")).andExpect(status().isOk());
    }

    @Test
    void getSalesIsPublic() throws Exception {
        mockMvc.perform(get("/api/sales")).andExpect(status().isOk());
    }

    @Test
    void postBrandWithoutAuthIsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/brands")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"description\":\"y\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void postBrandWithAuthIsAllowed() throws Exception {
        mockMvc.perform(post("/api/brands")
                        .with(httpBasic("admin", "admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"description\":\"y\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void putBrandWithoutAuthIsUnauthorized() throws Exception {
        mockMvc.perform(put("/api/brands/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"description\":\"y\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void putBrandWithAuthIsAllowed() throws Exception {
        mockMvc.perform(put("/api/brands/1")
                        .with(httpBasic("admin", "admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"description\":\"y\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void deleteBrandWithoutAuthIsUnauthorized() throws Exception {
        mockMvc.perform(delete("/api/brands/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deleteBrandWithAuthIsAllowed() throws Exception {
        mockMvc.perform(delete("/api/brands/1")
                        .with(httpBasic("admin", "admin")))
                .andExpect(status().isNoContent());
    }

    @Test
    void invalidCredentialsAreUnauthorized() throws Exception {
        mockMvc.perform(post("/api/brands")
                        .with(httpBasic("admin", "wrong-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\"}"))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest(name = "{0} {1} as non-admin returns 403")
    @MethodSource("writeRoutes")
    void writeAsNonAdminIsForbidden(String method, String path, String body, int expectedAuthStatus) throws Exception {
        MockHttpServletRequestBuilder rb = buildRequest(method, path, body, false)
                .with(user("viewer").roles("USER"));
        mockMvc.perform(rb).andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "{0} {1} as admin returns {3}")
    @MethodSource("writeRoutes")
    void writeAsAdminIsAllowed(String method, String path, String body, int expectedAuthStatus) throws Exception {
        MockHttpServletRequestBuilder rb = buildRequest(method, path, body, false)
                .with(user("admin").roles("ADMIN"));
        mockMvc.perform(rb).andExpect(status().is(expectedAuthStatus));
    }

    @Test
    void exposesBCryptEncoder() {
        assertThat(passwordEncoder).isInstanceOf(BCryptPasswordEncoder.class);
    }

    @Test
    void encodesAndMatchesRawPassword() {
        String hash = passwordEncoder.encode("s3cret");
        assertThat(hash).startsWith("$2");
        assertThat(passwordEncoder.matches("s3cret", hash)).isTrue();
        assertThat(passwordEncoder.matches("wrong", hash)).isFalse();
    }
}
