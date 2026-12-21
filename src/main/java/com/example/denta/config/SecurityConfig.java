package com.example.denta.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

import com.example.denta.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService accounts(PatientRepository patients, PasswordEncoder encoder,
                                @Value("${clinic.admin-password}") String configured) throws IOException {
        String adminHash = encoder.encode(configured.isBlank() ? localAdminPassword() : configured);
        return username -> {
            if ("admin".equals(username)) {
                return User.withUsername(username).password(adminHash).roles("ADMIN").build();
            }
            String hash = patients.passwordHash(username)
                    .orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
            return User.withUsername(username).password(hash).roles("PATIENT").build();
        };
    }

    private String localAdminPassword() throws IOException {
        Path file = Path.of("data", "admin-password.txt");
        Files.createDirectories(file.getParent());
        if (Files.notExists(file)) {
            Files.writeString(file, UUID.randomUUID().toString(), StandardOpenOption.CREATE_NEW);
        }
        String password = Files.readString(file).strip();
        if (password.isEmpty()) {
            throw new IOException("Empty local admin password file");
        }
        return password;
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/styles.css", "/js/**",
                                "/images/**", "/fonts/**", "/api/session", "/api/schedule").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/register").anonymous()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/appointments", "/api/appointments/**").hasRole("PATIENT")
                        .anyRequest().denyAll())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req, res, ex) -> res.setStatus(401))
                        .accessDeniedHandler((req, res, ex) -> res.setStatus(403)))
                .requestCache(cache -> cache.disable())
                .formLogin(form -> form.loginProcessingUrl("/api/login")
                        .successHandler((req, res, auth) -> res.setStatus(204))
                        .failureHandler((req, res, ex) -> res.setStatus(401)).permitAll())
                .logout(logout -> logout.logoutUrl("/api/logout")
                        .logoutSuccessHandler((req, res, auth) -> res.setStatus(204)))
                .headers(headers -> headers.contentSecurityPolicy(policy -> policy.policyDirectives(
                        "default-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'self'")))
                .build();
    }
}
