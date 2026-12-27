package com.deskmate;

import com.deskmate.entity.Company;
import com.deskmate.entity.Role;
import com.deskmate.entity.User;
import com.deskmate.repository.CompanyRepository;
import com.deskmate.repository.UserRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.proc.SecurityContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(AuthIntegrationTest.TestRoleController.class)
class AuthIntegrationTest {

    @RestController
    static class TestRoleController {
        @GetMapping("/api/test-only/admin")
        @PreAuthorize("hasRole('ADMIN')")
        Map<String, String> adminOnly() {
            return Map.of("ok", "true");
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private SecretKey jwtSecretKey;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
        companyRepository.deleteAll();
    }

    @Test
    void signupCreatesCompanyAdminWithHashedPasswordAndWorkingJwt() throws Exception {
        String payload = jsonMapper.writeValueAsString(Map.of(
            "companyName", "Acme Support",
            "name", "Alice Admin",
            "email", "Alice@Acme.example",
            "password", "StrongPass123!"
        ));

        MvcResult result = mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.user.companyName").value("Acme Support"))
            .andExpect(jsonPath("$.user.name").value("Alice Admin"))
            .andExpect(jsonPath("$.user.email").value("alice@acme.example"))
            .andExpect(jsonPath("$.user.role").value("ADMIN"))
            .andExpect(jsonPath("$.user.widgetKey").isNotEmpty())
            .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
            .andReturn();

        JsonNode json = jsonMapper.readTree(result.getResponse().getContentAsString());
        String token = json.get("token").asString();

        User saved = userRepository.findByEmailWithCompany("alice@acme.example").orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo("StrongPass123!");
        assertThat(passwordEncoder.matches("StrongPass123!", saved.getPasswordHash())).isTrue();
        assertThat(saved.getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getCompany().getWidgetKey()).startsWith("dm_");

        mockMvc.perform(get("/api/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(saved.getId()))
            .andExpect(jsonPath("$.companyId").value(saved.getCompany().getId()))
            .andExpect(jsonPath("$.email").value("alice@acme.example"))
            .andExpect(jsonPath("$.role").value("ADMIN"));

        mockMvc.perform(post("/api/auth/logout")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().isNoContent());
    }

    @Test
    void signupWithDuplicateEmailReturns409Json() throws Exception {
        String first = jsonMapper.writeValueAsString(Map.of(
            "companyName", "Company One",
            "name", "Alice",
            "email", "alice@example.com",
            "password", "StrongPass123!"
        ));
        String duplicate = jsonMapper.writeValueAsString(Map.of(
            "companyName", "Company Two",
            "name", "Other Alice",
            "email", "ALICE@example.com",
            "password", "AnotherPass123!"
        ));

        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(first))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(duplicate))
            .andExpect(status().isConflict())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.error").value("Conflict"))
            .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void signupWithInvalidInputReturns400JsonWithFieldErrors() throws Exception {
        String payload = jsonMapper.writeValueAsString(Map.of(
            "companyName", "",
            "name", "Alice",
            "email", "not-an-email",
            "password", "short"
        ));

        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.fieldErrors.companyName").exists())
            .andExpect(jsonPath("$.fieldErrors.email").exists())
            .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void loginWithValidCredentialsReturns200AndJwt() throws Exception {
        createUser("Acme", "Alice", "alice@acme.example", "StrongPass123!", Role.ADMIN);

        String loginPayload = jsonMapper.writeValueAsString(Map.of(
            "email", "alice@acme.example",
            "password", "StrongPass123!"
        ));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginPayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.user.email").value("alice@acme.example"))
            .andExpect(jsonPath("$.user.role").value("ADMIN"));
    }

    @Test
    void loginWithWrongPasswordReturns401Json() throws Exception {
        createUser("Acme", "Alice", "alice@acme.example", "StrongPass123!", Role.ADMIN);

        String loginPayload = jsonMapper.writeValueAsString(Map.of(
            "email", "alice@acme.example",
            "password", "WrongPassword!"
        ));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginPayload))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void loginWithUnknownEmailReturns401Json() throws Exception {
        String loginPayload = jsonMapper.writeValueAsString(Map.of(
            "email", "nobody@acme.example",
            "password", "StrongPass123!"
        ));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginPayload))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void meWithMissingTokenReturns401Json() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.path").value("/api/auth/me"));
    }

    @Test
    void meWithMalformedTokenReturns401Json() throws Exception {
        mockMvc.perform(get("/api/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt-token"))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.message").value("Invalid or expired token."));
    }

    @Test
    void meWithTamperedTokenReturns401Json() throws Exception {
        User user = createUser("Acme", "Alice", "alice@acme.example", "StrongPass123!", Role.ADMIN);
        Instant now = Instant.now();
        String validToken = encodeToken(jwtSecretKey, String.valueOf(user.getId()), now, now.plusSeconds(600));
        String tamperedToken = tamperSignature(validToken);

        mockMvc.perform(get("/api/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tamperedToken))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.message").value("Invalid or expired token."));
    }

    @Test
    void meWithTokenSignedByDifferentKeyReturns401Json() throws Exception {
        User user = createUser("Acme", "Alice", "alice@acme.example", "StrongPass123!", Role.ADMIN);
        byte[] otherBytes = new byte[32];
        new SecureRandom().nextBytes(otherBytes);
        SecretKey otherKey = new SecretKeySpec(otherBytes, "HmacSHA256");

        Instant now = Instant.now();
        String forgedToken = encodeToken(otherKey, String.valueOf(user.getId()), now, now.plusSeconds(600));

        mockMvc.perform(get("/api/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + forgedToken))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void meWithExpiredTokenReturns401Json() throws Exception {
        User user = createUser("Acme", "Alice", "alice@acme.example", "StrongPass123!", Role.ADMIN);
        Instant issued = Instant.now().minusSeconds(3600);
        Instant expired = Instant.now().minusSeconds(600);
        String expiredToken = encodeToken(jwtSecretKey, String.valueOf(user.getId()), issued, expired);

        mockMvc.perform(get("/api/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void agentAccessingAdminOnlyEndpointReturns403Json() throws Exception {
        User agent = createUser("Acme", "Bob", "bob@acme.example", "StrongPass123!", Role.AGENT);
        Instant now = Instant.now();
        String agentToken = encodeToken(jwtSecretKey, String.valueOf(agent.getId()), now, now.plusSeconds(600));

        mockMvc.perform(get("/api/test-only/admin")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken))
            .andExpect(status().isForbidden())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(403))
            .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void unknownEndpointWithValidTokenReturns404Json() throws Exception {
        User admin = createUser("Acme", "Alice", "alice@acme.example", "StrongPass123!", Role.ADMIN);
        Instant now = Instant.now();
        String token = encodeToken(jwtSecretKey, String.valueOf(admin.getId()), now, now.plusSeconds(600));

        mockMvc.perform(get("/api/does-not-exist")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"));
    }

    private User createUser(String companyName, String name, String email, String rawPassword, Role role) {
        Company company = companyRepository.save(new Company(companyName, "dm_test_" + System.nanoTime()));
        return userRepository.save(new User(company, name, email, passwordEncoder.encode(rawPassword), role));
    }

    private String encodeToken(SecretKey key, String subject, Instant issuedAt, Instant expiresAt) {
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<SecurityContext>(key));
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer("deskmate")
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .subject(subject)
            .build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private String tamperSignature(String token) {
        int lastDot = token.lastIndexOf('.');
        assertThat(lastDot).isGreaterThan(0);
        char lastChar = token.charAt(token.length() - 1);
        char replacement = lastChar == 'A' ? 'B' : 'A';
        return token.substring(0, token.length() - 1) + replacement;
    }
}
