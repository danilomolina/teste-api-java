package com.materimperium.config;

import com.materimperium.security.BearerTokenFilter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    @ConfigurationProperties(prefix = "app.security")
    public SecurityTokenProperties securityTokenProperties() {
        return new SecurityTokenProperties();
    }

    @Bean
    public BearerTokenFilter bearerTokenFilter(SecurityTokenProperties properties) {
        Map<String, List<String>> tokenRoles = new HashMap<>();

        if (properties.getTokens() != null) {
            properties.getTokens().forEach((token, roles) -> {
                List<String> roleList = Arrays.stream(roles.split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.toList());
                tokenRoles.put(token, roleList);
            });
        }

        return new BearerTokenFilter(tokenRoles);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                    BearerTokenFilter bearerTokenFilter) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/upload").hasRole("ENVIO")
                .requestMatchers(HttpMethod.GET, "/progress/**").hasAnyRole("ENVIO", "CONSULTA")
                .requestMatchers(HttpMethod.GET, "/result/**").hasRole("CONSULTA")
                .requestMatchers("/h2-console/**").permitAll()
                .anyRequest().authenticated()
            )
            .headers(headers -> headers.frameOptions(frame -> frame.disable())) // H2 Console
            .addFilterBefore(bearerTokenFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    public static class SecurityTokenProperties {
        private Map<String, String> tokens = new HashMap<>();

        public Map<String, String> getTokens() {
            return tokens;
        }

        public void setTokens(Map<String, String> tokens) {
            this.tokens = tokens;
        }
    }
}
