package dev.alonso.ocao.security;

import dev.alonso.ocao.gateway.dto.ApiError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Optional;

import static dev.alonso.ocao.utils.Constants.PROJECT_ATTR;

@Component
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    private final ProjectRepository projectRepository;
    private final ObjectMapper objectMapper;

    public ApiKeyAuthFilter(ProjectRepository projectRepository, ObjectMapper objectMapper) {
        this.projectRepository = projectRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // true → NO se aplica el filtro
        return !request.getRequestURI().startsWith("/v1/chat/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        // Falta el header o no empieza con "Bearer"
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            writeUnauthorized(response);
            return;
        }

        String apiKey = authHeader.substring(7).trim();
        if (apiKey.isEmpty()) {
            writeUnauthorized(response);
            return;
        }

        String hash = ApiKeyHasher.hash(apiKey);

        Optional<Project> opt = projectRepository.findByApiKeyHash(hash);

        if (opt.isEmpty() || !opt.get().isActive()) {
            writeUnauthorized(response);
            return;
        }

        // Válida → disponible para el controller sin re-consultar BD
        request.setAttribute(PROJECT_ATTR, opt.get());
        filterChain.doFilter(request, response);
    }

    /**
     * Un Filter corre ANTES del DispatcherServlet, así que GlobalExceptionHandler
     * nunca lo intercepta. Se escribe la respuesta directamente aquí.
     */
    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        ApiError body = new ApiError(
                new ApiError.ErrorDetail(
                        "Invalid or missing API key",
                        "authentication_error",
                        "unauthorized"
                )
        );
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}