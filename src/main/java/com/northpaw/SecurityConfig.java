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

                                                .requestMatchers("/admin/**").hasRole("ADMIN")
                                                .requestMatchers("/inventory/sync").hasRole("ADMIN")
                                                .requestMatchers("/inventory/**").hasAnyRole("ADMIN", "STAFF")
                                                .requestMatchers("/css/**", "/error").permitAll()

                                                .requestMatchers(HttpMethod.GET, "/products/new")
                                                .hasAnyRole("ADMIN", "STAFF")
                                                .requestMatchers(HttpMethod.POST, "/products")
                                                .hasAnyRole("ADMIN", "STAFF")

                                                .requestMatchers("/", "/about", "/centres", "/products").permitAll()
                                                .requestMatchers(HttpMethod.GET, "/products/*").permitAll()
                                                .requestMatchers("/login", "/register").permitAll()
                                                .requestMatchers(HttpMethod.POST, "/register").permitAll()

                                                .anyRequest().authenticated())

                                .formLogin(form -> form
                                                .loginPage("/login")
                                                .loginProcessingUrl("/login")
                                                .defaultSuccessUrl("/")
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
