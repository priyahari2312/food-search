package com.nutriplan.foodsearch.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Central OpenAPI 3 configuration.
 *
 * Registers:
 * - API title, version, description, contact, and licence
 * - Server URLs (local dev + placeholder for staging/prod)
 * - X-API-Key security scheme (ready for when Security is added)
 * - Reusable error response components (400, 422, 429, 500, 502, 503)
 *   so individual @Operation annotations can reference them by name
 *   rather than redefining the schema every time.
 */
@Configuration
public class OpenApiConfig {

    @Value("${spring.application.name:food-search-service}")
    private String appName;

    /** Security scheme name — referenced in @SecurityRequirement on each operation. */
    public static final String API_KEY_SCHEME = "X-API-Key";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(apiInfo())
            .servers(servers())
            .addSecurityItem(new SecurityRequirement().addList(API_KEY_SCHEME))
            .components(components());
    }

    // ── Info ──────────────────────────────────────────────────────────────

    private Info apiInfo() {
        return new Info()
            .title("NutriPlan Food Search API")
            .version("1.0.0")
            .description("""
                REST API for searching USDA food nutrition data and evaluating
                food suitability against patient dietary constraints.

                ## Features
                - Search foods by name (backed by USDA FoodData Central)
                - Redis-cached results (5-minute TTL)
                - Patient constraint evaluation: SAFE / WARNING / VIOLATION verdict
                - Multi-condition merging — strictest limit wins per nutrient
                - Allergen flagging

                ## Authentication
                All endpoints require an `X-API-Key` header (configured in v2).
                """)
            .contact(new Contact()
                .name("Tech Warriors — ReDi School Copenhagen")
                .email("techwarriors@redi-school.org"))
            .license(new License()
                .name("MIT")
                .url("https://opensource.org/licenses/MIT"));
    }

    // ── Servers ───────────────────────────────────────────────────────────

    private List<Server> servers() {
        return List.of(
            new Server()
                .url("http://localhost:8080")
                .description("Local development"),
            new Server()
                .url("https://api.nutriplan.dev")
                .description("Staging (placeholder)")
        );
    }

    // ── Components (security + reusable error responses) ──────────────────

    private Components components() {
        return new Components()
            .addSecuritySchemes(API_KEY_SCHEME, apiKeyScheme())
            .addResponses("400", errorResponse("Bad request — missing or invalid query parameter"))
            .addResponses("422", errorResponse("Unprocessable entity — invalid request body or unknown condition"))
            .addResponses("429", errorResponse("Too many requests — USDA API rate limit exceeded"))
            .addResponses("500", errorResponse("Internal server error — unexpected failure"))
            .addResponses("502", errorResponse("Bad gateway — USDA API returned an error"))
            .addResponses("503", errorResponse("Service unavailable — USDA API is unreachable"));
    }

    /**
     * X-API-Key header scheme.
     * Documented now so the Swagger UI shows the padlock icon on each
     * operation — ready to activate once Security is wired in.
     */
    private SecurityScheme apiKeyScheme() {
        return new SecurityScheme()
            .type(SecurityScheme.Type.APIKEY)
            .in(SecurityScheme.In.HEADER)
            .name(API_KEY_SCHEME)
            .description("API key passed in the X-API-Key request header");
    }

    /**
     * Builds a reusable ApiResponse with an inline ApiErrorResponse schema.
     * Individual @Operation annotations reference these as:
     *   @ApiResponse(responseCode = "400", ref = "#/components/responses/400")
     */
    private ApiResponse errorResponse(String description) {
        return new ApiResponse()
            .description(description)
            .content(new Content()
                .addMediaType("application/json",
                    new MediaType().schema(apiErrorSchema())));
    }

    /**
     * Inline schema matching ApiErrorResponse.
     * Kept inline here (rather than auto-generated from the class) so the
     * Swagger UI renders a clean example regardless of whether
     * ApiErrorResponse is on the classpath scan path.
     */
    @SuppressWarnings("unchecked")
    private Schema<?> apiErrorSchema() {
        return new Schema<>()
            .type("object")
            .addProperty("status",    new Schema<>().type("integer").example(400))
            .addProperty("error",     new Schema<>().type("string").example("Bad request"))
            .addProperty("message",   new Schema<>().type("string").example("Required parameter 'query' is missing"))
            .addProperty("traceId",   new Schema<>().type("string").example("a3f2b1c9"))
            .addProperty("timestamp", new Schema<>().type("string").format("date-time"))
            .addProperty("fieldErrors", new Schema<>().type("array")
                .items(new Schema<>()
                    .addProperty("field",   new Schema<>().type("string").example("patient.weightKg"))
                    .addProperty("message", new Schema<>().type("string").example("must be positive"))))
            .addProperty("retryAfterSeconds", new Schema<>().type("integer").example(60));
    }
}
