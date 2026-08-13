package com.poly.hospital_support.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI hospitalSupportOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Hospital Support API")
                .description("Tài liệu và giao diện kiểm thử API của hệ thống hỗ trợ bệnh viện.")
                .version("1.0.0")
                .contact(new Contact().name("HealthTech Team")));
    }
}
