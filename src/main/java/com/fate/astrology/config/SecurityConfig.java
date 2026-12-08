package com.fate.astrology.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public org.springframework.security.core.userdetails.UserDetailsService userDetailsService() {
        return new org.springframework.security.provisioning.InMemoryUserDetailsManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // 1. Статика, PWA и авторизация
                        .requestMatchers("/", "/manifest.json", "/sw.js").permitAll()
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/images/cards/**", "/fonts/**", "/uploads/**").permitAll()
                        .requestMatchers("/login", "/register", "/api/auth/**", "/generate-lore").permitAll()

                        // 2. Основные страницы и API
                        .requestMatchers("/main", "/encyclopedia", "/profile", "/profile/**", "/feed", "/posts/create").permitAll()
                        .requestMatchers("/divination", "/divination/**", "/api/divination/**", "/api/zodiac/**").permitAll()
                        .requestMatchers("/admin", "/admin/**", "/api/admin/**").permitAll()

                        .anyRequest().authenticated()
                )
                .securityContext(context -> context
                        .securityContextRepository(new HttpSessionSecurityContextRepository())
                )
                .formLogin(form -> form.disable())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                );

        return http.build();
    }
}
