package br.ucb.teste.software.gerenciadorfuncionarios.auth.configs;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.models.PathItem.HttpMethod;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.type.LogicalType;

@Configuration
@OpenAPIDefinition(info = @Info(title = "UCB Employee Manager", version = "0.1",
        description = "Keep the cookies returned by the server. Fetch /auth/csrf before writes. "
                + "Session cookies expire after 30 minutes. See the README for setup and examples."))
@SecurityScheme(name = "session", type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.COOKIE, paramName = "staff_session")
@SecurityScheme(name = "csrf", type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.HEADER, paramName = "X-XSRF-TOKEN")
public class ApiConfig {
    @Bean
    JsonMapperBuilderCustomizer strictStrings() {
        return mapper -> mapper.withCoercionConfig(LogicalType.Textual, config -> config
                .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail));
    }

    @Bean
    OpenApiCustomizer responses() {
        return spec -> spec.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, op) -> {
            boolean session = path.startsWith("/api/") || path.equals("/auth/me");
            boolean write = method != HttpMethod.GET;
            var security = new SecurityRequirement();
            var responses = op.getResponses();
            if (session) security.addList("session");
            if (write) security.addList("csrf");
            if (session || write) op.addSecurityItem(security);
            if (session || path.equals("/auth/login")) {
                responses.addApiResponse("401", new ApiResponse().description("Authentication required or invalid"));
            }
            if (write) {
                responses.addApiResponse("403", new ApiResponse().description("Missing permission or CSRF protection"));
            }
            if (op.getRequestBody() != null) {
                responses.addApiResponse("400", new ApiResponse().description("Invalid request"));
            }
            if (path.contains("{id}")) {
                responses.addApiResponse("404", new ApiResponse().description("Employee not found"));
            }
            if (path.equals("/auth/register") || (write && path.startsWith("/api/"))) {
                responses.addApiResponse("409", new ApiResponse().description("Duplicate or stale data"));
            }
        }));
    }
}
