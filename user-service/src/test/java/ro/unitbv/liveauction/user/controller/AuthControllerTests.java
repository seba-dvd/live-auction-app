package ro.unitbv.liveauction.user.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import ro.unitbv.liveauction.user.repository.WalletRepository;

import static org.assertj.core.api.Assertions.assertThat;

/** POST /api/auth/register through the whole Spring MVC stack, on H2 (profile "test"). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTests {

    @Autowired MockMvc mvc;
    @Autowired WalletRepository walletRepository;

    @Test
    void registerAnswers201WithUserDtoAndLocation() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body("reg.ok", "reg.ok@example.com")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/users/reg.ok"))
                .andExpect(jsonPath("$.username").value("reg.ok"))
                .andExpect(jsonPath("$.email").value("reg.ok@example.com"))
                .andExpect(jsonPath("$.displayName").value("Reg Ok"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.password").doesNotExist());

        assertThat(walletRepository.findByUsername("reg.ok"))
                .hasValueSatisfying(wallet -> assertThat(wallet.getBalance()).isEqualTo(1000));
    }

    @Test
    void registerAnswers409ForTakenUsernameAndEmail() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(body("reg.dup", "reg.dup@example.com"))).andExpect(status().isCreated());

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body("reg.dup", "other@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body("reg.other", "reg.dup@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    void registerAnswers400WithTheInvalidFields() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"a b","email":"not-an-email","password":"short","displayName":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", "application/problem+json"))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.instance").value("/api/auth/register"))
                .andExpect(jsonPath("$.errors[*].field", hasItem("username")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("email")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("password")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("displayName")));
    }

    @Test
    void malformedJsonAnswers400ValidationFailed() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    static String body(String username, String email) {
        return """
                {"username":"%s","email":"%s","password":"parola-sigura-123","displayName":"Reg Ok"}
                """.formatted(username, email);
    }
}
