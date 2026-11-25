package com.essai.Test.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {
    // Adds the "Authorize" button: paste the token from /api/auth/login and every call sends it.
    @Bean
    fun openApi(): OpenAPI = OpenAPI()
        .info(Info().title("Bus Ticketing API").version("0.0.1").description("Booking, iHela payment and ticket validation"))
        .components(Components().addSecuritySchemes("bearer", SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
        .addSecurityItem(SecurityRequirement().addList("bearer"))
}
