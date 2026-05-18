package com.septeo.ulyses.technical.test.config;

import com.septeo.ulyses.technical.test.entity.Brand;
import com.septeo.ulyses.technical.test.entity.Vehicle;
import com.septeo.ulyses.technical.test.repository.BrandRepository;
import com.septeo.ulyses.technical.test.repository.SalesRepository;
import com.septeo.ulyses.technical.test.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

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

    private static final String BRAND_JSON = "{\"name\":\"X\",\"description\":\"y\"}";
    private static final String VEHICLE_JSON = "{\"model\":\"X\",\"year\":\"2024\",\"color\":\"Red\",\"brand\":{\"id\":1}}";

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

    @ParameterizedTest(name = "GET {0} is public")
    @ValueSource(strings = {
            "/api/brands",
            "/api/brands/1",
            "/api/vehicles",
            "/api/vehicles/1",
            "/api/sales",
            "/api/sales/brands/1",
            "/api/sales/vehicles/1",
            "/api/sales/vehicles/bestSelling"
    })
    void getEndpointsArePublic(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk());
    }

    static Stream<Arguments> writeRoutes() {
        return Stream.of(
                Arguments.of("POST", "/api/brands", BRAND_JSON, 201),
                Arguments.of("PUT", "/api/brands/1", BRAND_JSON, 200),
                Arguments.of("DELETE", "/api/brands/1", null, 204),
                Arguments.of("POST", "/api/vehicles", VEHICLE_JSON, 201),
                Arguments.of("PUT", "/api/vehicles/1", VEHICLE_JSON, 200),
                Arguments.of("DELETE", "/api/vehicles/1", null, 204)
        );
    }

    @ParameterizedTest(name = "{0} {1} without auth returns 401")
    @MethodSource("writeRoutes")
    void writeWithoutAuthIsUnauthorized(String method, String path, String body, int expectedAuthStatus) throws Exception {
        mockMvc.perform(buildRequest(method, path, body, false))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest(name = "{0} {1} with auth returns {3}")
    @MethodSource("writeRoutes")
    void writeWithAuthIsAllowed(String method, String path, String body, int expectedAuthStatus) throws Exception {
        mockMvc.perform(buildRequest(method, path, body, true))
                .andExpect(status().is(expectedAuthStatus));
    }

    @Test
    void invalidCredentialsAreUnauthorized() throws Exception {
        mockMvc.perform(post("/api/brands")
                        .with(httpBasic("admin", "wrong-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BRAND_JSON))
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

    private static MockHttpServletRequestBuilder buildRequest(String method, String path, String body, boolean authenticated) {
        MockHttpServletRequestBuilder rb = switch (method) {
            case "POST" -> post(path);
            case "PUT" -> put(path);
            case "DELETE" -> delete(path);
            default -> throw new IllegalArgumentException("Unsupported method: " + method);
        };
        if (body != null) {
            rb.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        if (authenticated) {
            rb.with(httpBasic("admin", "admin"));
        }
        return rb;
    }
}
