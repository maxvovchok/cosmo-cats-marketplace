package com.cosmocats.marketplace.security;

import com.cosmocats.marketplace.web.exception.ProblemFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** 401 and 403 from the security filters in the same RFC 9457 format as every other error. */
@Slf4j
@Component
@RequiredArgsConstructor
public class SecurityProblemHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final JsonMapper jsonMapper;

    /**
     * {@link AuthenticationServiceException} means we could not check the credentials at all (identity provider down or slow),
     * which is our problem, not the client's: 503 instead of 401.
     */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        if (exception instanceof AuthenticationServiceException) {
            log.warn("Cannot verify credentials for {}: {}", request.getRequestURI(), exception.getMessage());
            write(response, ProblemFactory.problem(HttpStatus.SERVICE_UNAVAILABLE, "authentication-unavailable",
                    "Authentication unavailable", "Credentials cannot be verified right now, try again later", request.getRequestURI()));
            return;
        }
        response.setHeader("WWW-Authenticate", "Bearer");
        write(response, ProblemFactory.problem(HttpStatus.UNAUTHORIZED, "unauthorized", "Unauthorized",
                "Authentication is required to access this resource", request.getRequestURI()));
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
            throws IOException {
        write(response, ProblemFactory.problem(HttpStatus.FORBIDDEN, "forbidden", "Forbidden",
                "You are not allowed to do this", request.getRequestURI()));
    }

    private void write(HttpServletResponse response, ProblemDetail problem) throws IOException {
        response.setStatus(problem.getStatus());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), problem);
    }
}
