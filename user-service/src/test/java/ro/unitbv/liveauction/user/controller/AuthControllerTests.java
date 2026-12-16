package ro.unitbv.liveauction.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static ro.unitbv.liveauction.user.controller.TestRequests.loginJson;
import static ro.unitbv.liveauction.user.controller.TestRequests.registerJson;

import java.nio.charset.StandardCharsets;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import ro.unitbv.liveauction.user.repository.WalletRepository;

/** POST /api/auth/register and /login through the whole Spring MVC stack, on H2 (profile "test"). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTests {

    @Autowired MockMvc mvc;
    @Autowired WalletRepository walletRepository;
    @Autowired JdbcTemplate jdbc;

    @Value("${app.jwt.secret}")
    String jwtSecret;

    @Test
    void registerAnswers201WithUserDtoAndLocation() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("reg.ok", "reg.ok@example.com")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/users/reg.ok"))
                .andExpect(jsonPath("$.username").value("reg.ok"))
                .andExpect(jsonPath("$.email").value("reg.ok@example.com"))
                .andExpect(jsonPath("$.displayName").value("Test User"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.password").doesNotExist());

        assertThat(walletRepository.findByUsername("reg.ok"))
                .hasValueSatisfying(wallet -> assertThat(wallet.getBalance()).isEqualTo(1000));
    }

    @Test
    void registerAnswers409ForTakenUsernameAndEmail() throws Exception {
        TestRequests.register(mvc, "reg.dup");

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("reg.dup", "other@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("reg.other", "reg.dup@example.com")))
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

    @Test
    void loginAnswers200WithTokenAndUser() throws Exception {
        TestRequests.register(mvc, "login.ok");

        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("login.ok", TestRequests.PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.user.username").value("login.ok"))
                .andExpect(jsonPath("$.user.roles[0]").value("ROLE_USER"))
                .andReturn().getResponse().getContentAsString();

        String token = com.jayway.jsonpath.JsonPath.read(json, "$.accessToken");
        Jwt jwt = NimbusJwtDecoder.withSecretKey(new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256")).macAlgorithm(MacAlgorithm.HS256).build().decode(token);
        assertThat(jwt.getSubject()).isEqualTo("login.ok");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("live-auction-user-service");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("ROLE_USER");
    }

    @Test
    void loginFailuresAnswer401InvalidCredentialsWithTheSameDetail() throws Exception {
        TestRequests.register(mvc, "login.bad");
        TestRequests.register(mvc, "login.off");
        jdbc.update("update users set enabled = false where username = 'login.off'");

        String wrongPassword = failedLogin("login.bad", "wrong-password");
        String unknownUser = failedLogin("nobody.here", TestRequests.PASSWORD);
        String disabled = failedLogin("login.off", TestRequests.PASSWORD);

        assertThat(unknownUser).isEqualTo(wrongPassword).isEqualTo(disabled);
    }

    /** Returns the {@code detail} of the 401 answer. */
    private String failedLogin(String username, String password) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(username, password)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(json, "$.detail");
    }
}
