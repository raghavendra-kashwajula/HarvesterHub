package com.harvesterhub.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final RoleBasedAuthSuccessHandler successHandler;

    public SecurityConfig(RoleBasedAuthSuccessHandler successHandler) {
        this.successHandler = successHandler;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Public resources and pages
                .requestMatchers(
                    "/", "/role-select", "/login", "/register",
                    "/recruitment", "/recruitment/{id}",
                    "/css/**", "/js/**", "/images/**", "/vendor/**", "/favicon.ico",
                    "/error", "/error/**"
                ).permitAll()
                // Admin only
                .requestMatchers("/admin/**").hasRole("ADMIN")
                // Owner operational and financial pages
                .requestMatchers(
                    "/owner/**",
                    "/machines/**",
                    "/work/**",
                    "/farmers/**",
                    "/finance/**",
                    "/fuel/**",
                    "/employees/**",
                    "/wages/**",
                    "/closing/**",
                    "/settings/**",
                    "/recruitment/manage/**"
                ).hasAnyRole("OWNER", "ADMIN")
                // Partnership & reporting shared with authorized Owners, Partners, Admins
                .requestMatchers(
                    "/partnerships/**",
                    "/approvals/**",
                    "/settlements/**",
                    "/reports/**",
                    "/audit/**"
                ).hasAnyRole("OWNER", "PARTNER", "ADMIN")
                .requestMatchers("/partner/**").hasAnyRole("PARTNER", "OWNER", "ADMIN")
                // Driver workspace
                .requestMatchers("/driver/**").hasAnyRole("DRIVER", "OWNER", "ADMIN")
                // Authenticated shared pages (Vault invitations, notifications, profile, role switch, job apply)
                .requestMatchers(
                    "/vault/**",
                    "/notifications/**",
                    "/profile/**",
                    "/switch-role",
                    "/recruitment/*/apply",
                    "/recruitment/my-applications",
                    "/recruitment/applications/*/withdraw"
                ).authenticated()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler(successHandler)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                .accessDeniedPage("/error/403")
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .sessionFixation(sf -> sf.migrateSession())
                .maximumSessions(3)
            )
            .headers(headers -> headers
                .contentTypeOptions(c -> {})
                .frameOptions(f -> f.sameOrigin())
                .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
            );
        return http.build();
    }
}
