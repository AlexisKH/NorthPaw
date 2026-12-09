package com.northpaw;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .authorizeHttpRequests(auth -> auth
                        // Admin only
                        .requestMatchers("/admin/**").hasRole("ADMIN")

                        // Admin and staff
                        .requestMatchers(HttpMethod.GET, "/products/new").hasAnyRole("ADMIN", "STAFF")
                        .requestMatchers(HttpMethod.POST, "/products").hasAnyRole("ADMIN", "STAFF")

                        // Public
                        .requestMatchers("/", "/about", "/centres", "/login", "/register", "/error").permitAll()

                        // Logged in
                        .requestMatchers("/products", "/products/**").hasAnyRole("ADMIN", "STAFF", "CUSTOMER")

                        .anyRequest().authenticated())

                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/", true)
                        .failureUrl("/login?error")
                        .permitAll())

                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll());

        return http.build();
    }
}
