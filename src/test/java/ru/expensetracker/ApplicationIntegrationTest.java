package ru.expensetracker;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    UserDetailsService userDetailsService;

    private RequestPostProcessor demo() {
        return user(userDetailsService.loadUserByUsername("demo@example.com"));
    }

    @Test
    void loginPageIsPublicAndRussianByDefault() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Вход")));
        mvc.perform(get("/login").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Sign in")));
    }

    @Test
    void pagesRequireLogin() throws Exception {
        mvc.perform(get("/expenses")).andExpect(status().is3xxRedirection());
    }

    @Test
    void allPagesRenderForDemoUser() throws Exception {
        for (String url : new String[]{"/", "/expenses", "/expenses/new", "/receipts", "/categories", "/budgets", "/reports", "/profile", "/recurring", "/notifications"}) {
            mvc.perform(get(url).with(demo())).andExpect(status().isOk());
        }
        mvc.perform(get("/").param("lang", "en").with(demo())).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("som")));
        mvc.perform(get("/reports/export").param("from", "2020-01-01").param("to", "2030-01-01").param("format", "xlsx").with(demo()))
                .andExpect(status().isOk());
    }

    @Test
    void createExpenseWithAutomaticCategory() throws Exception {
        mvc.perform(post("/expenses").with(csrf()).with(demo())
                        .param("amount", "120.50")
                        .param("expenseDate", "2025-03-15")
                        .param("merchant", "Аптека")
                        .param("description", "Витамины"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/expenses"));
    }

    @Test
    void apiLoginAndCreateExpense() throws Exception {
        MvcResult login = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"demo@example.com\",\"password\":\"demo123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        Matcher m = Pattern.compile("\"accessToken\":\"([^\"]+)\"").matcher(login.getResponse().getContentAsString());
        m.find();
        String token = m.group(1);

        mvc.perform(post("/api/v1/expenses").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 350, \"expenseDate\": \"2025-03-15\", \"merchant\": \"АЗС\", \"description\": \"Бензин АИ-92\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoryName").value("Топливо"));

        mvc.perform(get("/api/v1/reports/summary").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").exists());

        mvc.perform(get("/api/v1/expenses")).andExpect(status().isUnauthorized());
    }
}
