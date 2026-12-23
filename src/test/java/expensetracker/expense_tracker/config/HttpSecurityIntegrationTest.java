package expensetracker.expense_tracker.config;

import expensetracker.expense_tracker.entity.User;
import expensetracker.expense_tracker.service.JwtService;
import expensetracker.expense_tracker.service.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class HttpSecurityIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private FilterChainProxy securityFilterChain;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private UserService userService;

    private MockMvc mockMvc;

    // Prepare MockMvc with Spring Security filters.
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .addFilters(securityFilterChain)
                .build();
    }

    // Test 1: Missing JWT should return 401.
    @Test
    void missingTokenShouldReturn401() throws Exception {

        mockMvc.perform(get("/api/expenses"))
                .andExpect(status().isUnauthorized());
    }

    // Test 2: Invalid JWT should return 401.
    @Test
    void invalidTokenShouldReturn401() throws Exception {

        mockMvc.perform(get("/api/expenses")
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    // Test 3: Valid JWT should return 200.
    @Test
    void validTokenShouldReturn200() throws Exception {

        User user = userService.registerUser(
                "HTTP Test User",
                "http-" + UUID.randomUUID() + "@example.com",
                "TestPass123"
        );

        String token = jwtService.generateToken(user);

        mockMvc.perform(get("/api/expenses")
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + token))
                .andExpect(status().isOk());
    }

    // Test 4: Public categories need no JWT.
    @Test
    void publicCategoriesShouldReturn200() throws Exception {

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk());
    }

    // Test 5: Expired JWT should return 401.
    @Test
    void expiredTokenShouldReturn401() throws Exception {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("expense-tracker")
                .subject("5")
                .issuedAt(now.minusSeconds(1800))
                .expiresAt(now.minusSeconds(900))
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String expiredToken = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        mockMvc.perform(get("/api/expenses")
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }
}