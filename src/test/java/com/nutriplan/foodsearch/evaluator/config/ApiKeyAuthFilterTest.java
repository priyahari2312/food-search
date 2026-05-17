package com.nutriplan.foodsearch.evaluator.config;

import com.nutriplan.foodsearch.config.ApiKeyAuthFilter;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@DisplayName("ApiKeyAuthFilter")
class ApiKeyAuthFilterTest {

    private static final String VALID_KEY = "test-secret-key-xyz";
    private ApiKeyAuthFilter filter;

    @BeforeEach
    void setUp() {
        filter = new ApiKeyAuthFilter(VALID_KEY);
    }

    // ── shouldNotFilter() ─────────────────────────────────────────────────

    @Nested
    @DisplayName("shouldNotFilter()")
    class ShouldNotFilter {

        @Test
        @DisplayName("/swagger-ui/index.html is excluded")
        void swaggerUiExcluded() throws Exception {
            var req = new MockHttpServletRequest("GET", "/swagger-ui/index.html");
            assertThat(filter.shouldNotFilter(req)).isTrue();
        }

        @Test
        @DisplayName("/swagger-ui.html is excluded")
        void swaggerUiHtmlExcluded() throws Exception {
            var req = new MockHttpServletRequest("GET", "/swagger-ui.html");
            assertThat(filter.shouldNotFilter(req)).isTrue();
        }

        @Test
        @DisplayName("/v3/api-docs is excluded")
        void apiDocsExcluded() throws Exception {
            var req = new MockHttpServletRequest("GET", "/v3/api-docs");
            assertThat(filter.shouldNotFilter(req)).isTrue();
        }

        @Test
        @DisplayName("/v3/api-docs/swagger-config is excluded")
        void apiDocsSubpathExcluded() throws Exception {
            var req = new MockHttpServletRequest("GET", "/v3/api-docs/swagger-config");
            assertThat(filter.shouldNotFilter(req)).isTrue();
        }

        @Test
        @DisplayName("/webjars/** is excluded")
        void webjarsExcluded() throws Exception {
            var req = new MockHttpServletRequest("GET", "/webjars/swagger-ui/5.0.0/swagger-ui.css");
            assertThat(filter.shouldNotFilter(req)).isTrue();
        }

        @Test
        @DisplayName("/api/foods/health is excluded")
        void healthExcluded() throws Exception {
            var req = new MockHttpServletRequest("GET", "/api/foods/health");
            assertThat(filter.shouldNotFilter(req)).isTrue();
        }

        @Test
        @DisplayName("/api/foods/search is NOT excluded")
        void searchNotExcluded() throws Exception {
            var req = new MockHttpServletRequest("GET", "/api/foods/search");
            assertThat(filter.shouldNotFilter(req)).isFalse();
        }

        @Test
        @DisplayName("/api/foods/evaluate is NOT excluded")
        void evaluateNotExcluded() throws Exception {
            var req = new MockHttpServletRequest("POST", "/api/foods/evaluate");
            assertThat(filter.shouldNotFilter(req)).isFalse();
        }
    }

    // ── doFilterInternal() ────────────────────────────────────────────────

    @Nested
    @DisplayName("doFilterInternal()")
    class DoFilterInternal {

        @Test
        @DisplayName("valid key → filter chain continues")
        void validKeyPassesThrough() throws Exception {
            var req = new MockHttpServletRequest("GET", "/api/foods/search");
            req.addHeader("X-API-Key", VALID_KEY);
            var res = new MockHttpServletResponse();
            var chain = mock(FilterChain.class);

            filter.doFilterInternal(req, res, chain);

            verify(chain).doFilter(req, res);
            assertThat(res.getStatus()).isEqualTo(200); // not set by filter
        }

        @Test
        @DisplayName("missing key → 401 JSON response, chain not called")
        void missingKey401() throws Exception {
            var req = new MockHttpServletRequest("GET", "/api/foods/search");
            var res = new MockHttpServletResponse();
            var chain = mock(FilterChain.class);

            filter.doFilterInternal(req, res, chain);

            assertThat(res.getStatus()).isEqualTo(401);
            assertThat(res.getContentType()).contains("application/json");
            assertThat(res.getContentAsString()).contains("Missing API key");
            verifyNoInteractions(chain);
        }

        @Test
        @DisplayName("blank key → 401 JSON response")
        void blankKey401() throws Exception {
            var req = new MockHttpServletRequest("GET", "/api/foods/search");
            req.addHeader("X-API-Key", "   ");
            var res = new MockHttpServletResponse();
            var chain = mock(FilterChain.class);

            filter.doFilterInternal(req, res, chain);

            assertThat(res.getStatus()).isEqualTo(401);
            verifyNoInteractions(chain);
        }

        @Test
        @DisplayName("wrong key → 403 JSON response, chain not called")
        void wrongKey403() throws Exception {
            var req = new MockHttpServletRequest("GET", "/api/foods/search");
            req.addHeader("X-API-Key", "wrong-key");
            var res = new MockHttpServletResponse();
            var chain = mock(FilterChain.class);

            filter.doFilterInternal(req, res, chain);

            assertThat(res.getStatus()).isEqualTo(403);
            assertThat(res.getContentAsString()).contains("Invalid API key");
            verifyNoInteractions(chain);
        }

        @Test
        @DisplayName("error response body is valid JSON with status, error, message fields")
        void errorResponseIsJson() throws Exception {
            var req = new MockHttpServletRequest("GET", "/api/foods/search");
            var res = new MockHttpServletResponse();
            var chain = mock(FilterChain.class);

            filter.doFilterInternal(req, res, chain);

            String body = res.getContentAsString();
            assertThat(body).contains("\"status\"");
            assertThat(body).contains("\"error\"");
            assertThat(body).contains("\"message\"");
        }
    }

    // ── ConditionId enum ───────────────────────────────────────────────────

    @Nested
    @DisplayName("ConditionId enum")
    class ConditionIdEnum {

        @Test
        @DisplayName("TYPE_2_DIABETES getId() = type_2_diabetes")
        void diabetesId() {
            assertThat(com.nutriplan.foodsearch.evaluator.ConditionId.TYPE_2_DIABETES.getId())
                .isEqualTo("type_2_diabetes");
        }

        @Test
        @DisplayName("CKD_STAGE_3 getId() = ckd_stage_3")
        void ckdId() {
            assertThat(com.nutriplan.foodsearch.evaluator.ConditionId.CKD_STAGE_3.getId())
                .isEqualTo("ckd_stage_3");
        }

        @Test
        @DisplayName("fromId() deserialises wire-format string")
        void fromId() {
            assertThat(com.nutriplan.foodsearch.evaluator.ConditionId.fromId("type_2_diabetes"))
                .isEqualTo(com.nutriplan.foodsearch.evaluator.ConditionId.TYPE_2_DIABETES);
        }

        @Test
        @DisplayName("fromId() is case-insensitive")
        void fromIdCaseInsensitive() {
            assertThat(com.nutriplan.foodsearch.evaluator.ConditionId.fromId("CKD_STAGE_3"))
                .isEqualTo(com.nutriplan.foodsearch.evaluator.ConditionId.CKD_STAGE_3);
        }

        @Test
        @DisplayName("fromId() throws for unknown value")
        void fromIdUnknown() {
            org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> com.nutriplan.foodsearch.evaluator.ConditionId.fromId("unknown_xyz"));
        }
    }
}
