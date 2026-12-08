package com.careerconnect.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.util.Map;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper objectMapper) throws Exception {
        CsrfTokenRequestAttributeHandler requestHandler = new CsrfTokenRequestAttributeHandler();
        requestHandler.setCsrfRequestAttributeName(null);

        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(requestHandler)
            )
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
            .securityContext(ctx -> ctx.securityContextRepository(securityContextRepository()))
            .sessionManagement(sm -> sm
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .sessionFixation(sf -> sf.changeSessionId())
            )
            .authorizeHttpRequests(auth -> auth
                // Static frontend resources
                .requestMatchers(
                    "/", "/*.html", "/css/**", "/js/**", "/images/**", "/favicon.ico", "/error"
                ).permitAll()
                // Public auth & CSRF bootstrap endpoints
                .requestMatchers("/api/auth/register", "/api/auth/login", "/api/auth/logout", "/api/auth/csrf").permitAll()
                // Public job browsing
                .requestMatchers(HttpMethod.GET, "/api/jobs", "/api/jobs/{id:[0-9]+}").permitAll()
                // Authenticated session info & notifications
                .requestMatchers("/api/auth/me", "/api/notifications/**").authenticated()
                // Student-only endpoints
                .requestMatchers("/api/student/**", "/api/applications/mine", "/api/interviews/mine").hasRole("STUDENT")
                .requestMatchers(HttpMethod.POST, "/api/jobs/*/apply").hasRole("STUDENT")
                .requestMatchers(HttpMethod.POST, "/api/resumes/upload").hasRole("STUDENT")
                .requestMatchers(HttpMethod.GET, "/api/resumes/mine").hasRole("STUDENT")
                .requestMatchers(HttpMethod.DELETE, "/api/resumes/*").hasRole("STUDENT")
                // Recruiter-only endpoints (and Admin oversight where permitted via service/controller)
                .requestMatchers("/api/recruiter/**").hasRole("RECRUITER")
                .requestMatchers(HttpMethod.GET, "/api/jobs/mine").hasRole("RECRUITER")
                .requestMatchers(HttpMethod.POST, "/api/jobs").hasRole("RECRUITER")
                .requestMatchers(HttpMethod.PUT, "/api/jobs/*").hasRole("RECRUITER")
                .requestMatchers(HttpMethod.DELETE, "/api/jobs/*").hasAnyRole("RECRUITER", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/applications/*/status").hasRole("RECRUITER")
                .requestMatchers(HttpMethod.POST, "/api/interviews").hasRole("RECRUITER")
                .requestMatchers(HttpMethod.PUT, "/api/interviews/*").hasRole("RECRUITER")
                .requestMatchers(HttpMethod.GET, "/api/interviews/recruiter").hasRole("RECRUITER")
                // Resume download allowed for authenticated student owner, recruiter of applied job, or admin
                .requestMatchers(HttpMethod.GET, "/api/resumes/*/download").hasAnyRole("STUDENT", "RECRUITER", "ADMIN")
                // Admin-only endpoints
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, authEx) -> {
                    res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    objectMapper.writeValue(res.getOutputStream(), Map.of(
                        "status", 401,
                        "error", "Authentication required. Please log in."
                    ));
                })
                .accessDeniedHandler((req, res, accessEx) -> {
                    res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    objectMapper.writeValue(res.getOutputStream(), Map.of(
                        "status", 403,
                        "error", "You do not have permission to access this resource."
                    ));
                })
            );

        return http.build();
    }
}
