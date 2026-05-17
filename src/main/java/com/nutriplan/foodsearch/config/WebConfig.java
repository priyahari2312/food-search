package com.nutriplan.foodsearch.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(
                        "http://localhost:5173"                      // Vite dev server
                )
                .allowedMethods("GET", "POST")
                .allowedHeaders("Content-Type", "X-API-Key");    // explicit — no wildcard
    }
}
