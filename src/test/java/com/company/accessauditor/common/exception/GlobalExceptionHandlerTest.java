package com.company.accessauditor.common.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    private static final String SECRET_INTERNAL_MESSAGE = "connection string with password";

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void should_Return404_When_ResourceNotFound() throws Exception {
        mockMvc.perform(get("/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Employee with id '42' was not found"));
    }

    @Test
    void should_Return409_When_Conflict() throws Exception {
        mockMvc.perform(get("/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Email is already in use"));
    }

    @Test
    void should_Return422_When_BusinessRuleViolated() throws Exception {
        mockMvc.perform(get("/business-rule"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Department has active employees"));
    }

    @Test
    void should_Return400WithFieldErrors_When_RequestBodyInvalid() throws Exception {
        mockMvc.perform(post("/validated")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(GlobalExceptionHandler.VALIDATION_FAILED_DETAIL))
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void should_HideInternalDetails_When_UnexpectedErrorOccurs() throws Exception {
        mockMvc.perform(get("/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value(GlobalExceptionHandler.UNEXPECTED_ERROR_DETAIL))
                .andExpect(content().string(not(containsString(SECRET_INTERNAL_MESSAGE))));
    }

    @RestController
    static class ThrowingController {

        @GetMapping("/not-found")
        void notFound() {
            throw new ResourceNotFoundException("Employee", 42);
        }

        @GetMapping("/conflict")
        void conflict() {
            throw new ConflictException("Email is already in use");
        }

        @GetMapping("/business-rule")
        void businessRule() {
            throw new BusinessRuleException("Department has active employees");
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException(SECRET_INTERNAL_MESSAGE);
        }

        @PostMapping("/validated")
        void validated(@Valid @RequestBody NamedRequest request) {
            // Validation fails before the body is used.
        }
    }

    record NamedRequest(@NotBlank String name) {
    }
}
