package com.warehouse.config;

import com.warehouse.security.filter.JwtAuthFilter;
import com.warehouse.security.service.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider())
                .authorizeHttpRequests(auth -> auth
                        // Public endpoints
                        .requestMatchers("/auth/**").permitAll()
                        .requestMatchers("/actuator/**").permitAll()
                        .requestMatchers("/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                        // Warehouse operations - require authentication
                        .requestMatchers(HttpMethod.POST, "/inbound/**").hasAuthority("INBOUND_EXECUTE")
                        .requestMatchers(HttpMethod.POST, "/outbound/**").hasAuthority("OUTBOUND_EXECUTE")
                        .requestMatchers(HttpMethod.POST, "/stocktaking/**").hasAuthority("STOCKTAKING_EXECUTE")
                        .requestMatchers(HttpMethod.PUT, "/stocktaking/*/review").hasAuthority("STOCKTAKING_REVIEW")

                        // Product management
                        .requestMatchers(HttpMethod.POST, "/products/**").hasAuthority("PRODUCT_CREATE")
                        .requestMatchers(HttpMethod.GET, "/products/**").hasAuthority("PRODUCT_READ")
                        .requestMatchers(HttpMethod.PUT, "/products/**").hasAuthority("PRODUCT_UPDATE")
                        .requestMatchers(HttpMethod.DELETE, "/products/**").hasAuthority("PRODUCT_DELETE")

                        // Warehouse management
                        .requestMatchers(HttpMethod.POST, "/warehouses/**").hasAuthority("WAREHOUSE_CREATE")
                        .requestMatchers(HttpMethod.GET, "/warehouses/**").hasAuthority("WAREHOUSE_READ")
                        .requestMatchers(HttpMethod.PUT, "/warehouses/**").hasAuthority("WAREHOUSE_UPDATE")
                        .requestMatchers(HttpMethod.DELETE, "/warehouses/**").hasAuthority("WAREHOUSE_DELETE")

                        // User management
                        .requestMatchers("/users/**").hasAuthority("USER_READ")
                        .requestMatchers("/roles/**").hasAuthority("ROLE_MANAGE")

                        // All other requests require authentication
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("http://localhost:3000", "http://localhost:5173"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
