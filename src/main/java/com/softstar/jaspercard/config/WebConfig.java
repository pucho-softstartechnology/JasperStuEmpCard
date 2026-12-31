package com.softstar.jaspercard.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Lets JavaScript on the Liferay portal pages call this service. Only the
 * configured Liferay origin is allowed.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String liferayOrigin;

    public WebConfig(CardProperties props) {
        this.liferayOrigin = props.liferayBaseUrlOrDefault();
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(liferayOrigin)
                .allowedMethods("GET")
                .allowedHeaders("X-Api-Key", "Content-Type");
    }
}
