package com.billing.config;

import com.billing.service.ImageStorageService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Makes the uploaded item pictures available at /uploads/... */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final ImageStorageService images;

    public WebConfig(ImageStorageService images) {
        this.images = images;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(images.getDir().toUri().toString())
                .setCachePeriod(86400);
    }
}
