package com.conectavalle.backend.security.handler;

import com.conectavalle.backend.common.exception.ApiError;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class SecurityErrorHandler
        implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final JsonMapper jsonMapper;

    private final BearerTokenAuthenticationEntryPoint entryPoint = new BearerTokenAuthenticationEntryPoint();

    private final BearerTokenAccessDeniedHandler deniedHandler = new BearerTokenAccessDeniedHandler();

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception) throws IOException {

        entryPoint.commence(request, response, exception);

        String challenge = "Bearer";

        if (exception instanceof OAuth2AuthenticationException oauth) {

            String code = oauth.getError().getErrorCode();

            if ("invalid_token".equals(code)
                    || "invalid_request".equals(code)) {

                challenge += " error=\"" + code + "\"";
            }
        }

        response.setHeader(
                HttpHeaders.WWW_AUTHENTICATE,
                challenge);

        int status = response.getStatus();

        writeError(
                request,
                response,
                status,
                status == 400
                        ? "Solicitud de autenticación inválida"
                        : "Autenticación requerida o token inválido");
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception) throws IOException {

        boolean csrfError = exception instanceof CsrfException;

        if (!csrfError) {
            deniedHandler.handle(request, response, exception);
        }

        writeError(
                request,
                response,
                403,
                csrfError
                        ? "Token CSRF inválido o ausente"
                        : "No tienes permisos para acceder a este recurso");
    }

    private void writeError(
            HttpServletRequest request,
            HttpServletResponse response,
            int status,
            String message) throws IOException {

        if (response.isCommitted()) {
            return;
        }

        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ApiError error = new ApiError(
                Instant.now(),
                status,
                message,
                request.getRequestURI(),
                Map.of());

        jsonMapper.writeValue(response.getOutputStream(), error);
    }
}