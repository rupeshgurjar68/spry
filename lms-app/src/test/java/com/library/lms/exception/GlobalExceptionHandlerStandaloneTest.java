package com.library.lms.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.library.lms.dto.AuthRequest;
import jakarta.validation.Valid;
import java.sql.SQLException;
import java.util.Collections;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessResourceUsageException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exercises {@link GlobalExceptionHandler} without starting the full application context.
 */
class GlobalExceptionHandlerStandaloneTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new ExceptionThrowingController())
                .setValidator(validator)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void mapsNotFound() throws Exception {
        mockMvc.perform(get("/ex/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void mapsBadRequest() throws Exception {
        mockMvc.perform(get("/ex/bad-request"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void mapsConflict() throws Exception {
        mockMvc.perform(get("/ex/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void mapsValidationFailure() throws Exception {
        mockMvc.perform(post("/ex/valid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.violations").exists());
    }

    @Test
    void mapsConstraintViolationException() throws Exception {
        mockMvc.perform(get("/ex/constraint-violation"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void mapsBadCredentials() throws Exception {
        mockMvc.perform(get("/ex/bad-credentials"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void mapsAccessDenied() throws Exception {
        mockMvc.perform(get("/ex/access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void mapsDataIntegrityViolation() throws Exception {
        mockMvc.perform(get("/ex/data-integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DATABASE_INTEGRITY"));
    }

    @Test
    void mapsTransientDataAccess() throws Exception {
        mockMvc.perform(get("/ex/transient-db"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("DATABASE_TRANSIENT"));
    }

    @Test
    void mapsGenericDataAccess() throws Exception {
        mockMvc.perform(get("/ex/data-access"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("DATABASE_ACCESS"));
    }

    @Test
    void mapsUnhandledException() throws Exception {
        mockMvc.perform(get("/ex/unhandled"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));
    }

    @SuppressWarnings("unused")
    @RestController
    static class ExceptionThrowingController {

        @GetMapping("/ex/not-found")
        public void notFound() {
            throw new NotFoundException("missing");
        }

        @GetMapping("/ex/bad-request")
        public void badRequest() {
            throw new BadRequestException("nope");
        }

        @GetMapping("/ex/conflict")
        public void conflict() {
            throw new ConflictException("dup");
        }

        @PostMapping("/ex/valid")
        public void validBody(@Valid @RequestBody AuthRequest body) {}

        @GetMapping("/ex/constraint-violation")
        public void constraintViolation() {
            throw new ConstraintViolationException(Collections.emptySet());
        }

        @GetMapping("/ex/bad-credentials")
        public void badCredentials() {
            throw new BadCredentialsException("bad");
        }

        @GetMapping("/ex/access-denied")
        public void accessDenied() {
            throw new AccessDeniedException("no");
        }

        @GetMapping("/ex/data-integrity")
        public void dataIntegrity() {
            throw new DataIntegrityViolationException("x", new SQLException("unique index violation"));
        }

        @GetMapping("/ex/transient-db")
        public void transientDb() {
            throw new QueryTimeoutException("timeout", null);
        }

        @GetMapping("/ex/data-access")
        public void dataAccess() {
            throw new InvalidDataAccessResourceUsageException("bad usage");
        }

        @GetMapping("/ex/unhandled")
        public void unhandled() {
            throw new IllegalStateException("boom");
        }
    }
}
