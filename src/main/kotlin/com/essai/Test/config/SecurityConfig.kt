package com.essai.Test.config

import com.nimbusds.jose.jwk.source.ImmutableSecret
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpMethod
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter
import org.springframework.security.web.SecurityFilterChain
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

@Configuration
@EnableMethodSecurity // allows @PreAuthorize on individual endpoints
class SecurityConfig(@Value("\${jwt.secret}") secret: String) {

    private val key: SecretKey = run {
        require(secret.toByteArray().size >= 32) { "jwt.secret (JWT_SECRET) must be at least 32 bytes for HS256" }
        SecretKeySpec(secret.toByteArray(), "HmacSHA256")
    }

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() } // stateless JWT API, no cookies
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                it.requestMatchers("/api/auth/**", "/error").permitAll()
                    // The provider calls this without a user token; it only triggers a server-side check.
                    .requestMatchers(HttpMethod.POST, "/api/payments/callback").permitAll()
                    // shortcut: Swagger is public; restrict or disable (springdoc.api-docs.enabled=false) in production.
                    .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/tickets/validate").hasRole("CONTROLLER")
                    .requestMatchers("/api/admin/**").hasRole("ADMIN")
                    .requestMatchers("/api/controller/**").hasAnyRole("CONTROLLER", "ADMIN")
                    .anyRequest().hasAnyRole("PASSENGER", "CONTROLLER", "ADMIN")
            }
            .oauth2ResourceServer { rs ->
                rs.jwt { it.jwtAuthenticationConverter(jwtAuthenticationConverter()) }
                rs.authenticationEntryPoint { _, res, _ -> writeProblem(res, 401, "Unauthorized", "Missing, invalid or expired token") }
                rs.accessDeniedHandler { _, res, _ -> writeProblem(res, 403, "Forbidden", "You don't have permission to do this") }
            }
            // Same JSON shape as GlobalExceptionHandler, for errors raised before a controller is reached.
            .exceptionHandling {
                it.authenticationEntryPoint { _, res, _ -> writeProblem(res, 401, "Unauthorized", "Missing, invalid or expired token") }
                it.accessDeniedHandler { _, res, _ -> writeProblem(res, 403, "Forbidden", "You don't have permission to do this") }
            }
        return http.build()
    }

    @Bean
    fun jwtEncoder(): JwtEncoder = NimbusJwtEncoder(ImmutableSecret(key))

    @Bean
    fun jwtDecoder(): JwtDecoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build()

    private fun writeProblem(res: HttpServletResponse, status: Int, title: String, detail: String) {
        res.status = status
        res.contentType = "application/problem+json"
        if (status == 401) res.setHeader("WWW-Authenticate", "Bearer")
        res.writer.write("""{"type":"about:blank","title":"$title","status":$status,"detail":"$detail"}""")
    }

    // Turns the token's "role" claim into ROLE_<role> so hasRole(...) works.
    private fun jwtAuthenticationConverter() = JwtAuthenticationConverter().apply {
        setJwtGrantedAuthoritiesConverter(JwtGrantedAuthoritiesConverter().apply {
            setAuthoritiesClaimName("role")
            setAuthorityPrefix("ROLE_")
        })
    }
}
