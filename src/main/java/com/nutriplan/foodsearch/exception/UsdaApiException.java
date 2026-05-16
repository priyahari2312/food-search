package com.nutriplan.foodsearch.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

/**
 * Thrown when the USDA FoodData Central API returns a 4xx response
 * that indicates a client-side problem (bad API key, malformed request).
 *
 * Thrown by: UsdaApiClient
 * HTTP status: 502 Bad Gateway
 *
 * <p>We return 502 rather than forwarding the USDA status code because:
 * <ul>
 *   <li>A 403 from USDA means our API key is wrong — that is our
 *       configuration problem, not the calling client's fault.</li>
 *   <li>A 400 from USDA means we built a bad request — again our fault.</li>
 * </ul>
 * The upstream status is preserved as {@code upstreamStatus} for logging.
 */
public class UsdaApiException extends NutriPlanException {

    private final int upstreamStatus;

    public UsdaApiException(HttpClientErrorException cause) {
        super(HttpStatus.BAD_GATEWAY,
            "USDA API returned an error: %d %s"
                .formatted(cause.getStatusCode().value(), cause.getStatusText()),
            cause);
        this.upstreamStatus = cause.getStatusCode().value();
    }

    public int getUpstreamStatus() {
        return upstreamStatus;
    }
}
