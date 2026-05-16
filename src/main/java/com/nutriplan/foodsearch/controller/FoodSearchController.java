package com.nutriplan.foodsearch.controller;

import com.nutriplan.foodsearch.model.Food;
import com.nutriplan.foodsearch.service.FoodSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/foods")
@RequiredArgsConstructor
@Validated
@Tag(
        name = "Food search",
        description = "Search USDA FoodData Central for nutrition data. Results are cached in Redis for 5 minutes."
)
public class FoodSearchController {

    private final FoodSearchService foodSearchService;

    // ── GET /api/foods/search ─────────────────────────────────────────────

    @Operation(
            summary = "Search foods by name",
            description = """
            Searches the USDA FoodData Central database for foods matching
            the given query string. Results include key macro and micronutrients
            per 100g serving.

            Results are cached in Redis with a 5-minute TTL. Repeated searches
            for the same term (case-insensitive) return the cached result
            without calling the USDA API.
            """,
            security = @SecurityRequirement(name = "X-API-Key")
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Foods found — list may be empty if no results match",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = Food.class)),
                            examples = @ExampleObject(
                                    name = "chicken example",
                                    value = """
                        [
                          {
                            "id": "171705",
                            "name": "Chicken, broilers or fryers, breast, meat only, raw",
                            "caloriesKcal": 120.0,
                            "proteinG": 22.5,
                            "fatG": 2.6,
                            "carbsG": 0.0,
                            "fiberG": 0.0,
                            "sodiumMg": 74.0,
                            "potassiumMg": 220.0,
                            "phosphorusMg": 220.0
                          }
                        ]
                        """
                            )
                    )
            ),
            @ApiResponse(responseCode = "400", ref = "#/components/responses/400"),
            @ApiResponse(responseCode = "429", ref = "#/components/responses/429"),
            @ApiResponse(responseCode = "502", ref = "#/components/responses/502"),
            @ApiResponse(responseCode = "503", ref = "#/components/responses/503")
    })
    @GetMapping("/search")
    public Optional<ResponseEntity<List<Food>>> search(
            @Parameter(
                    description = "Food name to search for. Minimum 2 characters.",
                    example = "chicken",
                    required = true
            )
            @RequestParam
            @Size(min = 2, message = "query must be at least 2 characters")
            String query
    ) {
        return Optional.of(foodSearchService.search(query)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build()));
    }

    // ── GET /api/foods/health ─────────────────────────────────────────────

    @Operation(
            summary = "Health check",
            description = "Returns 'ok' when the service is running. Used by Docker and Kubernetes liveness probes.",
            security = @SecurityRequirement(name = "X-API-Key")
    )
    @ApiResponse(
            responseCode = "200",
            description = "Service is running",
            content = @Content(
                    mediaType = "text/plain",
                    schema = @Schema(type = "string", example = "ok")
            )
    )
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("ok");
    }
}
