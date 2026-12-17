package ro.unitbv.liveauction.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** /api/users/** with the X-User-Name header that the api-gateway adds. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserControllerTests {

    @Autowired MockMvc mvc;

    @Test
    void meReturnsTheCallersAccount() throws Exception {
        TestRequests.register(mvc, "me.ana");

        mvc.perform(get("/api/users/me").header(UserHeaders.USER_NAME, "me.ana"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("me.ana"))
                .andExpect(jsonPath("$.email").value("me.ana@example.com"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"));
    }

    @Test
    void withoutTheGatewayHeaderTheAnswerIs401() throws Exception {
        mvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void unknownUserIs404UserNotFound() throws Exception {
        mvc.perform(get("/api/users/me").header(UserHeaders.USER_NAME, "ghost.user"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        mvc.perform(get("/api/users/ghost.user").header(UserHeaders.USER_NAME, "someone"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    void updateMeChangesDisplayNameAndEmail() throws Exception {
        TestRequests.register(mvc, "upd.ana");

        mvc.perform(put("/api/users/me").header(UserHeaders.USER_NAME, "upd.ana")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"Ana P.","email":"ana.p@example.com"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Ana P."))
                .andExpect(jsonPath("$.email").value("ana.p@example.com"));
    }

    @Test
    void updateMeKeepingTheOwnEmailIsAllowedButAnotherUsersEmailIs409() throws Exception {
        TestRequests.register(mvc, "upd.one");
        TestRequests.register(mvc, "upd.two");

        mvc.perform(put("/api/users/me").header(UserHeaders.USER_NAME, "upd.one")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"New Name","email":"upd.one@example.com"}
                                """))
                .andExpect(status().isOk());
        mvc.perform(put("/api/users/me").header(UserHeaders.USER_NAME, "upd.one")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"New Name","email":"upd.two@example.com"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    void publicProfileHasOnlyUsernameAndDisplayName() throws Exception {
        TestRequests.register(mvc, "pub.ana");

        mvc.perform(get("/api/users/pub.ana").header(UserHeaders.USER_NAME, "someone"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("pub.ana"))
                .andExpect(jsonPath("$.displayName").value("Test User"))
                .andExpect(jsonPath("$.email").doesNotExist());
    }
}
