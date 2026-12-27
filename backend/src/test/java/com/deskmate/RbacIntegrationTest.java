package com.deskmate;

import com.deskmate.entity.Company;
import com.deskmate.entity.Faq;
import com.deskmate.entity.Role;
import com.deskmate.entity.User;
import com.deskmate.repository.CompanyRepository;
import com.deskmate.repository.FaqRepository;
import com.deskmate.repository.UserRepository;
import com.deskmate.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RbacIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private FaqRepository faqRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private Company company;
    private User admin;
    private User agent;
    private String adminToken;
    private String agentToken;
    private Faq existingFaq;

    @BeforeEach
    void setUp() {
        faqRepository.deleteAll();
        userRepository.deleteAll();
        companyRepository.deleteAll();

        company = companyRepository.save(new Company("Northwind", "dm_northwind_" + System.nanoTime()));
        String hash = passwordEncoder.encode("StrongPass123!");
        admin = userRepository.save(new User(company, "Alice Admin", "alice@nw.example", hash, Role.ADMIN));
        agent = userRepository.save(new User(company, "Bob Agent", "bob@nw.example", hash, Role.AGENT));

        adminToken = jwtService.generateToken(admin);
        agentToken = jwtService.generateToken(agent);

        existingFaq = faqRepository.save(new Faq(
            company,
            "Do you offer a free trial?",
            "Yes, every new account gets 14 days free."
        ));
    }

    @Test
    void adminCanCreateReadSearchUpdateAndDeleteFaqsWithPagination() throws Exception {
        String createBody = jsonMapper.writeValueAsString(Map.of(
            "question", "How long does shipping take?",
            "answer", "Standard shipping takes 3 to 5 business days."
        ));

        MvcResult createdResult = mockMvc.perform(post("/api/faqs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createBody))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.question").value("How long does shipping take?"))
            .andReturn();

        long createdId = jsonMapper.readTree(createdResult.getResponse().getContentAsString())
            .get("id").asLong();

        mockMvc.perform(get("/api/faqs")
                .param("page", "0")
                .param("size", "1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get("/api/faqs")
                .param("q", "shipping")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].id").value(createdId));

        String updateBody = jsonMapper.writeValueAsString(Map.of(
            "question", "How long does express shipping take?",
            "answer", "Express shipping takes 2 business days."
        ));

        mockMvc.perform(put("/api/faqs/" + createdId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.question").value("How long does express shipping take?"));

        mockMvc.perform(delete("/api/faqs/" + createdId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/faqs/" + createdId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
            .andExpect(status().isNotFound());
    }

    @Test
    void adminCanAddListAndGetTeamMembersWithoutExposingPasswordHash() throws Exception {
        String body = jsonMapper.writeValueAsString(Map.of(
            "name", "Carol Agent",
            "email", "Carol@nw.example",
            "password", "StrongPass123!"
        ));

        MvcResult result = mockMvc.perform(post("/api/team/agents")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value("carol@nw.example"))
            .andExpect(jsonPath("$.role").value("AGENT"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist())
            .andReturn();

        JsonNode created = jsonMapper.readTree(result.getResponse().getContentAsString());
        long carolId = created.get("id").asLong();

        mockMvc.perform(get("/api/team/" + carolId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(carolId))
            .andExpect(jsonPath("$.email").value("carol@nw.example"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist());

        // Duplicate email returns 409
        mockMvc.perform(post("/api/team/agents")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));

        // Added agent can log in and receives AGENT role
        String loginBody = jsonMapper.writeValueAsString(Map.of(
            "email", "carol@nw.example",
            "password", "StrongPass123!"
        ));
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.role").value("AGENT"))
            .andExpect(jsonPath("$.user.companyId").value(company.getId()));
    }

    @Test
    void agentCanReadAndSearchFaqsAndViewTeam() throws Exception {
        mockMvc.perform(get("/api/faqs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/faqs")
                .param("q", "trial")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/faqs/" + existingFaq.getId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(existingFaq.getId()));

        mockMvc.perform(get("/api/team")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/team/" + admin.getId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(admin.getId()));
    }

    @Test
    void agentCannotCreateFaqReturns403() throws Exception {
        String body = jsonMapper.writeValueAsString(Map.of(
            "question", "Unauthorized?",
            "answer", "Should fail."
        ));

        mockMvc.perform(post("/api/faqs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403));

        assertThat(faqRepository.count()).isEqualTo(1);
    }

    @Test
    void agentCannotEditFaqReturns403() throws Exception {
        String body = jsonMapper.writeValueAsString(Map.of(
            "question", "Edited by agent",
            "answer", "Should fail."
        ));

        mockMvc.perform(put("/api/faqs/" + existingFaq.getId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403));

        Faq reloaded = faqRepository.findByIdAndCompanyId(existingFaq.getId(), company.getId()).orElseThrow();
        assertThat(reloaded.getQuestion()).isEqualTo(existingFaq.getQuestion());
    }

    @Test
    void agentCannotDeleteFaqReturns403() throws Exception {
        mockMvc.perform(delete("/api/faqs/" + existingFaq.getId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403));

        assertThat(faqRepository.findByIdAndCompanyId(existingFaq.getId(), company.getId())).isPresent();
    }

    @Test
    void agentCannotAddAgentReturns403() throws Exception {
        String body = jsonMapper.writeValueAsString(Map.of(
            "name", "Blocked Agent",
            "email", "blocked@nw.example",
            "password", "StrongPass123!"
        ));

        mockMvc.perform(post("/api/team/agents")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403));

        assertThat(userRepository.count()).isEqualTo(2);
    }

    @Test
    void unauthenticatedRequestsToFaqsAndTeamReturn401() throws Exception {
        mockMvc.perform(get("/api/faqs"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/team"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));
    }
}
