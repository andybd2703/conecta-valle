package com.conectavalle.backend.common.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void handlesRequestExceptionWithCustomStatusAndMessage() throws Exception {
        mockMvc.perform(get("/test/request-exception"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El municipio no es válido."))
                .andExpect(jsonPath("$.path").value("/test/request-exception"));
    }

    @Test
    void handlesUnreadableJsonBody() throws Exception {
        mockMvc.perform(post("/test/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{malformed"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("El cuerpo de la solicitud es inválido o tiene un formato incorrecto."));
    }

    @Test
    void handlesMissingRequestParam() throws Exception {
        mockMvc.perform(get("/test/required-param"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Falta el parámetro obligatorio: version"));
    }

    @Test
    void handlesTypeMismatch() throws Exception {
        mockMvc.perform(get("/test/typed-param").param("id", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("El parámetro 'id' tiene un tipo o formato inválido."));
    }

    @Test
    void preservesResponseStatusExceptionReason() throws Exception {
        mockMvc.perform(get("/test/response-status-with-reason"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Razón específica de conflicto"));
    }

    @Test
    void fallsBackToDefaultMessageWhenResponseStatusReasonIsBlank() throws Exception {
        mockMvc.perform(get("/test/response-status-without-reason"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Conflicto al procesar la solicitud"));
    }

    @RestController
    static class TestController {

        @GetMapping("/test/request-exception")
        void throwRequestException() {
            throw new RequestException(HttpStatus.BAD_REQUEST, "El municipio no es válido.");
        }

        @PostMapping("/test/body")
        void acceptBody(@RequestBody Map<String, Object> body) {
        }

        @GetMapping("/test/required-param")
        void requireParam(@RequestParam Long version) {
        }

        @GetMapping("/test/typed-param")
        void typedParam(@RequestParam Long id) {
        }

        @GetMapping("/test/response-status-with-reason")
        void throwWithReason() {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Razón específica de conflicto");
        }

        @GetMapping("/test/response-status-without-reason")
        void throwWithoutReason() {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }
}
