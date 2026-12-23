package app.slotly.shared;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

/**
 * Documentation de l'API, visible sur /swagger-ui.html.
 * {@code @SecurityScheme} déclare le HTTP Basic, ce qui affiche le bouton « Authorize » ;
 * {@code @SecurityRequirement} l'applique à tous les endpoints. À adapter avec Keycloak en phase 2.
 */
@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(
        info = @Info(title = "RDV Pro API", version = "v1", description = "API de prise de rendez-vous"),
        security = @SecurityRequirement(name = "basicAuth"))
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
class OpenApiConfig {
}
