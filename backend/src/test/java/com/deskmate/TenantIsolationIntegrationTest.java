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
class TenantIsolationIntegrationTest {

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

    private Company companyA;
    private Company companyB;
    private User adminA;
    private User agentA;
    private User adminB;
    private User agentB;
    private String adminAToken;
    private String agentAToken;
    private Faq faqA;
    private Faq faqB;

    @BeforeEach
    void setUp() {
        faqRepository.deleteAll();
        userRepository.deleteAll();
        companyRepository.deleteAll();

        companyA = companyRepository.save(new Company("Company A", "dm_company_a_" + System.nanoTime()));
        companyB = companyRepository.save(new Company("Company B", "dm_company_b_" + System.nanoTime()));

        String hash = passwordEncoder.encode("StrongPass123!");
        adminA = userRepository.save(new User(companyA, "Alice A", "alice@a.example", hash, Role.ADMIN));
        agentA = userRepository.save(new User(companyA, "Aaron A", "aaron@a.example", hash, Role.AGENT));
        adminB = userRepository.save(new User(companyB, "Bella B", "bella@b.example", hash, Role.ADMIN));
        agentB = userRepository.save(new User(companyB, "Ben B", "ben@b.example", hash, Role.AGENT));

        adminAToken = jwtService.generateToken(adminA);
        agentAToken = jwtService.generateToken(agentA);

        faqA = faqRepository.save(new Faq(
            companyA,
            "What is Company A refund policy?",
            "Refunds are processed within 7 days. Shared keyword: shipping."
        ));
        faqB = faqRepository.save(new Faq(
            companyB,
            "What is Company B secret pricing?",
            "Exclusive enterprise rate with keyword: zebracorn. Shared keyword: shipping."
        ));
    }

    @Test
    void adminCannotReadAnotherCompanysFaq() throws Exception {
        mockMvc.perform(get("/api/faqs/" + faqB.getId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAToken))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.message").value("FAQ not found."));
    }

    @Test
    void agentCannotReadAnotherCompanysFaq() throws Exception {
        mockMvc.perform(get("/api/faqs/" + faqB.getId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentAToken))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.message").value("FAQ not found."));
    }

    @Test
    void adminCannotEditAnotherCompanysFaqAndRecordUnchanged() throws Exception {
        String body = jsonMapper.writeValueAsString(Map.of(
            "question", "Hacked question",
            "answer", "Hacked answer"
        ));

        mockMvc.perform(put("/api/faqs/" + faqB.getId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

        Faq reloaded = faqRepository.findByIdAndCompanyId(faqB.getId(), companyB.getId()).orElseThrow();
        assertThat(reloaded.getQuestion()).isEqualTo(faqB.getQuestion());
        assertThat(reloaded.getAnswer()).isEqualTo(faqB.getAnswer());
    }

    @Test
    void adminCannotDeleteAnotherCompanysFaqAndRecordStillExists() throws Exception {
        mockMvc.perform(delete("/api/faqs/" + faqB.getId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAToken))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));

        assertThat(faqRepository.findByIdAndCompanyId(faqB.getId(), companyB.getId())).isPresent();
    }

    @Test
    void faqListOnlyReturnsOwnCompanyFaqs() throws Exception {
        mockMvc.perform(get("/api/faqs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].id").value(faqA.getId()));
    }

    @Test
    void faqSearchOnlyReturnsOwnCompanyMatches() throws Exception {
        // Unique keyword belonging strictly to Company B must return 0 matches for Company A.
        mockMvc.perform(get("/api/faqs")
                .param("q", "zebracorn")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(0))
            .andExpect(jsonPath("$.content.length()").value(0));

        // Shared keyword must only return Company A's FAQ.
        mockMvc.perform(get("/api/faqs")
                .param("q", "shipping")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentAToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].id").value(faqA.getId()));

        // Literal LIKE wildcard must be escaped and not match unrelated FAQs.
        mockMvc.perform(get("/api/faqs")
                .param("q", "%")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void teamListOnlyReturnsOwnCompanyMembers() throws Exception {
        mockMvc.perform(get("/api/team")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[*].email").value(org.hamcrest.Matchers.containsInAnyOrder(
                adminA.getEmail(),
                agentA.getEmail()
            )));

        mockMvc.perform(get("/api/team")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentAToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[*].email").value(org.hamcrest.Matchers.containsInAnyOrder(
                adminA.getEmail(),
                agentA.getEmail()
            )));
    }

    @Test
    void cannotReadAnotherCompanysTeamMember() throws Exception {
        mockMvc.perform(get("/api/team/" + adminB.getId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAToken))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.message").value("Team member not found."));

        mockMvc.perform(get("/api/team/" + agentB.getId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentAToken))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void spoofedCompanyIdWhenCreatingFaqIsIgnored() throws Exception {
        String body = jsonMapper.writeValueAsString(Map.of(
            "companyId", companyB.getId(),
            "company_id", companyB.getId(),
            "question", "Do you ship worldwide?",
            "answer", "Yes, to over 40 countries."
        ));

        MvcResult result = mockMvc.perform(post("/api/faqs")
                .param("companyId", String.valueOf(companyB.getId()))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andReturn();

        JsonNode json = jsonMapper.readTree(result.getResponse().getContentAsString());
        long createdId = json.get("id").asLong();

        assertThat(faqRepository.findByIdAndCompanyId(createdId, companyA.getId())).isPresent();
        assertThat(faqRepository.findByIdAndCompanyId(createdId, companyB.getId())).isEmpty();
    }

    @Test
    void spoofedCompanyIdAndRoleWhenAddingAgentAreIgnored() throws Exception {
        String body = jsonMapper.writeValueAsString(Map.of(
            "companyId", companyB.getId(),
            "company_id", companyB.getId(),
            "role", "ADMIN",
            "name", "New Agent",
            "email", "newagent@a.example",
            "password", "StrongPass123!"
        ));

        MvcResult result = mockMvc.perform(post("/api/team/agents")
                .param("companyId", String.valueOf(companyB.getId()))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("AGENT"))
            .andReturn();

        JsonNode json = jsonMapper.readTree(result.getResponse().getContentAsString());
        long createdId = json.get("id").asLong();

        User saved = userRepository.findByIdAndCompanyId(createdId, companyA.getId()).orElseThrow();
        assertThat(saved.getRole()).isEqualTo(Role.AGENT);
        assertThat(userRepository.findByIdAndCompanyId(createdId, companyB.getId())).isEmpty();
    }
}
