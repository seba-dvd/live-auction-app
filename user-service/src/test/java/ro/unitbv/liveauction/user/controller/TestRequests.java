package ro.unitbv.liveauction.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Request bodies and shortcuts shared by the MockMvc tests. */
final class TestRequests {

    /** A fresh random password per test run: no credential is written in the code. */
    static final String PASSWORD = UUID.randomUUID().toString();

    private TestRequests() { }

    static String registerJson(String username, String email) {
        return """
                {"username":"%s","email":"%s","password":"%s","displayName":"Test User"}
                """.formatted(username, email, PASSWORD);
    }

    static String loginJson(String username, String password) {
        return """
                {"username":"%s","password":"%s"}
                """.formatted(username, password);
    }

    /** Registers {@code username} with the email {@code <username>@example.com}. */
    static void register(MockMvc mvc, String username) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(username, username + "@example.com")))
                .andExpect(status().isCreated());
    }
}
