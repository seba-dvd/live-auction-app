package ro.unitbv.liveauction.auction.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** The error responses of docs/api-contracts.md §3, produced through a controller that exists only for this test. */
@WebMvcTest(controllers = GlobalExceptionHandlerTest.FailingController.class)
@Import(GlobalExceptionHandlerTest.FailingController.class)
class GlobalExceptionHandlerTest {

    @Autowired MockMvc mvc;

    @Test
    void invalidBodyListsTheFields() throws Exception {
        expectProblem(mvc.perform(post("/test/body").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\" \",\"price\":0}")), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.instance").value("/test/body"))
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors[?(@.field == 'title')].message").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'price')].message").exists());
    }

    @Test
    void unreadableJsonIsAValidationError() throws Exception {
        expectProblem(mvc.perform(post("/test/body").contentType(MediaType.APPLICATION_JSON).content("{")),
                400, "VALIDATION_FAILED");
    }

    @Test
    void apiExceptionKeepsItsStatusCodeAndDetail() throws Exception {
        expectProblem(mvc.perform(get("/test/api")), 404, "AUCTION_NOT_FOUND")
                .andExpect(jsonPath("$.detail").value("Licitația nu există."));
    }

    @Test
    void unexpectedErrorHidesItsDetails() throws Exception {
        expectProblem(mvc.perform(get("/test/unexpected")), 500, "INTERNAL_ERROR")
                .andExpect(jsonPath("$.detail").value("A apărut o eroare neprevăzută."));
    }

    @Test
    void missingUserNameIsUnauthorized() throws Exception {
        expectProblem(mvc.perform(get("/test/user")), 401, "UNAUTHORIZED");
    }

    @Test
    void unknownRouteAndWrongMethodHaveACode() throws Exception {
        expectProblem(mvc.perform(get("/test/nothing")), 404, "NOT_FOUND");
        expectProblem(mvc.perform(post("/test/api")), 405, "METHOD_NOT_ALLOWED");
    }

    private static ResultActions expectProblem(ResultActions result, int expectedStatus, String code)
            throws Exception {
        return result.andExpect(status().is(expectedStatus))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value(code));
    }

    record Body(@NotBlank String title, @Min(1) long price) { }

    @RestController
    static class FailingController {

        @PostMapping("/test/body")
        void body(@Valid @RequestBody Body body) { }

        @GetMapping("/test/api")
        void api() {
            throw new ApiException(ErrorCode.AUCTION_NOT_FOUND, "Licitația nu există.");
        }

        @GetMapping("/test/unexpected")
        void unexpected() {
            throw new IllegalStateException("secret internal detail");
        }

        @GetMapping("/test/user")
        void user(@RequestHeader("X-User-Name") String username) { }
    }
}
