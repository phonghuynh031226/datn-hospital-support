package com.poly.hospital_support.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class CorsConfig {

        @Bean
        public WebMvcConfigurer webMvcConfigurer() {
                return new WebMvcConfigurer() {

                        @Override
                        public void addCorsMappings(
                                        CorsRegistry registry) {
                                registry
                                                .addMapping("/**")
                                                .allowedOrigins(
                                                        "http://localhost:5173",
                                                        "https://datn.phonghuynh.dev"
                                                )
                                                .allowedMethods(
                                                                "GET",
                                                                "POST",
                                                                "PUT",
                                                                "DELETE",
                                                                "OPTIONS")
                                                .allowedHeaders("*")
                                                .allowCredentials(true);
                        }

                        @Override
                        public void addResourceHandlers(
                                        ResourceHandlerRegistry registry) {
                                /*
                                 * Ánh xạ URL:
                                 * http://localhost:8080/images/...
                                 *
                                 * tới thư mục vật lý:
                                 * hospital_support/uploads/images/...
                                 */
                                Path imageDirectory = Paths.get("d:/CODE/DU AN TOT NGHIEP/Backend/hospital_support/uploads/images")
                                                .toAbsolutePath().normalize();

                                String resourceLocation = imageDirectory.toUri().toString();

                                registry
                                                .addResourceHandler("/images/**")
                                                .addResourceLocations(resourceLocation);
                        }
                };
        }

}
