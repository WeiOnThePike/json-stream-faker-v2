package com.github.smartnose.jsonstreamfaker.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.AsyncSupportConfigurer;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.concurrent.TimeUnit;

/**
 * Web configuration for SSE connection settings
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * Configure async support with timeout values optimized for SSE connections
     */
    @Override
    public void configureAsyncSupport(AsyncSupportConfigurer configurer) {
        // Set a high timeout for async requests (5 minutes)
        configurer.setDefaultTimeout(300_000); // 5 minutes in milliseconds
        
        // Configure a custom task executor for async processing if needed
        // configurer.setTaskExecutor(...);
    }

    /**
     * Configure CORS settings for all endpoints
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Content-Type")
                .allowCredentials(false)
                .maxAge(3600); // 1 hour max age
    }

    /**
     * Configure caching for static resources
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/static/**")
                .addResourceLocations("classpath:/static/")
                .setCacheControl(CacheControl.maxAge(1, TimeUnit.HOURS));
                
        // Disable caching for SSE endpoint
        registry.addResourceHandler("/api/schemas/stream-updates/**")
                .setCacheControl(CacheControl.noCache());
    }
}
