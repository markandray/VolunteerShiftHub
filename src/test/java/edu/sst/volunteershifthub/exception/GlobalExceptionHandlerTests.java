package edu.sst.volunteershifthub.exception;

import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTests {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldHandleOrganizerProfileNotFound() throws Exception {

        mockMvc.perform(get("/test-errors/organizer"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Organizer profile not found"))
                .andExpect(jsonPath("$.path")
                        .value("/test-errors/organizer"))
                .andExpect(jsonPath("$.errors").isMap())
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void shouldHandleVolunteerShiftNotFound() throws Exception {

        mockMvc.perform(get("/test-errors/shift"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Volunteer shift not found"))
                .andExpect(jsonPath("$.path")
                        .value("/test-errors/shift"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void shouldHandleDuplicateOrganizerEmail() throws Exception {

        mockMvc.perform(get("/test-errors/duplicate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Organizer email already exists"))
                .andExpect(jsonPath("$.path")
                        .value("/test-errors/duplicate"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void shouldHandleInvalidRequest() throws Exception {

        mockMvc.perform(get("/test-errors/invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Invalid business request"))
                .andExpect(jsonPath("$.path")
                        .value("/test-errors/invalid"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void shouldHandleBodyValidation() throws Exception {

        mockMvc.perform(post("/test-errors/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Validation failed"))
                .andExpect(jsonPath("$.path")
                        .value("/test-errors/body"))
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void shouldHandleParameterValidation() throws Exception {

        mockMvc.perform(get("/test-errors/parameter")
                        .param("id", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Parameter validation failed"))
                .andExpect(jsonPath("$.path")
                        .value("/test-errors/parameter"))
                .andExpect(jsonPath("$.errors.id").exists());
    }

    @Test
    void shouldHandleConstraintViolation() throws Exception {

        mockMvc.perform(get("/test-errors/constraint"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Parameter validation failed"))
                .andExpect(jsonPath("$.path")
                        .value("/test-errors/constraint"))
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void shouldHandleMalformedJson() throws Exception {

        mockMvc.perform(post("/test-errors/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Malformed or unreadable request body"))
                .andExpect(jsonPath("$.errors").isMap());
    }

    @Test
    void shouldHandleIncorrectParameterType() throws Exception {

        mockMvc.perform(get("/test-errors/parameter")
                        .param("id", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Invalid parameter type"))
                .andExpect(jsonPath("$.errors.id").exists());
    }

    @Test
    void shouldHandleMissingRequiredParameter() throws Exception {

        mockMvc.perform(get("/test-errors/parameter"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Required parameter is missing"))
                .andExpect(jsonPath("$.errors.id").exists());
    }

    @Test
    void shouldPreserveMethodNotAllowed() throws Exception {

        mockMvc.perform(post("/test-errors/organizer"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.errors").isMap());
    }

    @Test
    void shouldPreserveUnsupportedMediaType() throws Exception {

        mockMvc.perform(post("/test-errors/body")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.errors").isMap());
    }

    @Test
    void shouldHandleUnexpectedException() throws Exception {

        mockMvc.perform(get("/test-errors/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message")
                        .value("Internal server error"))
                .andExpect(jsonPath("$.path")
                        .value("/test-errors/unexpected"))
                .andExpect(jsonPath("$.errors").isEmpty())
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist());
    }

    @Test
    void shouldPreserveFrameworkNotAcceptable() throws Exception {

        mockMvc.perform(get("/test-errors/framework-client"))
                .andExpect(status().isNotAcceptable())
                .andExpect(jsonPath("$.status").value(406))
                .andExpect(jsonPath("$.message").value("Not Acceptable"))
                .andExpect(jsonPath("$.path")
                        .value("/test-errors/framework-client"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void shouldPreserveFrameworkServiceUnavailable() throws Exception {

        mockMvc.perform(get("/test-errors/framework-server"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message")
                        .value("Internal server error"))
                .andExpect(jsonPath("$.errors").isEmpty())
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist());
    }

    @Test
    void shouldAlwaysReturn500FromCatchAll() {

        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/test-errors/direct");

        var response = handler.catchAll(
                new ResponseStatusException(HttpStatus.BAD_REQUEST),
                request);

        assertEquals(500, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(500, response.getBody().getStatus());
        assertEquals("Internal server error",
                response.getBody().getMessage());
        assertEquals("/test-errors/direct",
                response.getBody().getPath());
        assertTrue(response.getBody().getErrors().isEmpty());
    }

    @Test
    void shouldDeclareSpecificFrameworkExceptionHandlers()
            throws Exception {

        var methodHandler = GlobalExceptionHandler.class.getMethod(
                "handleMethodNotAllowed",
                HttpRequestMethodNotSupportedException.class,
                jakarta.servlet.http.HttpServletRequest.class);

        var mediaHandler = GlobalExceptionHandler.class.getMethod(
                "handleUnsupportedMediaType",
                HttpMediaTypeNotSupportedException.class,
                jakarta.servlet.http.HttpServletRequest.class);

        var methodAnnotation =
                methodHandler.getAnnotation(ExceptionHandler.class);

        var mediaAnnotation =
                mediaHandler.getAnnotation(ExceptionHandler.class);

        assertNotNull(methodAnnotation);
        assertNotNull(mediaAnnotation);

        assertArrayEquals(
                new Class<?>[]{
                    HttpRequestMethodNotSupportedException.class
                },
                methodAnnotation.value());

        assertArrayEquals(
                new Class<?>[]{
                    HttpMediaTypeNotSupportedException.class
                },
                mediaAnnotation.value());
    }

    @RestController
    @RequestMapping("/test-errors")
    static class TestController {

        @GetMapping("/organizer")
        public void organizerNotFound() {
            throw new OrganizerProfileNotFoundException(
                    "Organizer profile not found");
        }

        @GetMapping("/shift")
        public void shiftNotFound() {
            throw new VolunteerShiftNotFoundException(
                    "Volunteer shift not found");
        }

        @GetMapping("/duplicate")
        public void duplicateEmail() {
            throw new DuplicateOrganizerProfileEmailException(
                    "Organizer email already exists");
        }

        @GetMapping("/invalid")
        public void invalidRequest() {
            throw new InvalidRequestException(
                    "Invalid business request");
        }

        @PostMapping(
                value = "/body",
                consumes = MediaType.APPLICATION_JSON_VALUE)
        public String validateBody(
                @Valid @RequestBody TestRequest request) {

            return request.getName();
        }

        @GetMapping("/parameter")
        public Long validateParameter(
                @RequestParam("id") @Positive Long id) {

            return id;
        }

        @GetMapping("/constraint")
        public void constraintViolation() {

            try (ValidatorFactory factory =
                         Validation.buildDefaultValidatorFactory()) {

                TestRequest request = new TestRequest();
                request.setName("");

                throw new ConstraintViolationException(
                        factory.getValidator().validate(request));
            }
        }

        @GetMapping("/framework-client")
        public void frameworkClientError() {
            throw new ResponseStatusException(
                    HttpStatus.NOT_ACCEPTABLE);
        }

        @GetMapping("/framework-server")
        public void frameworkServerError() {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Simulated private server detail");
        }

        @GetMapping("/unexpected")
        public void unexpectedError() {

            throw new IllegalStateException(
                    "Simulated internal failure");
        }
    }

    public static class TestRequest {

        @NotBlank
        private String name;

        public TestRequest() {
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
