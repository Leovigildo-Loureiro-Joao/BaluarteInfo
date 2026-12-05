package com.igreja.api.configuration;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.igreja.api.components.JwtAuthenticationFilter;
import com.igreja.api.components.RlsIdentityFilter;
import com.igreja.api.components.RestAccessDeniedHandler;
import com.igreja.api.components.RestAuthenticationEntryPoint;
import com.igreja.api.services.UserService;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Value("${app.cors.allowed-origins:http://127.0.0.1:3000,http://localhost:3000,http://127.0.0.1:5173,http://localhost:5173,http://127.0.0.1:5500,http://localhost:5500}")
    private String allowedOrigins;

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RlsIdentityFilter rlsIdentityFilter;
    private final UserService userService;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            RlsIdentityFilter rlsIdentityFilter,
            UserService userService,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.rlsIdentityFilter = rlsIdentityFilter;
        this.userService = userService;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                 AuthenticationProvider authenticationProvider) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'; frame-ancestors 'none'; object-src 'none'; base-uri 'self'"))
                .referrerPolicy(referrer -> referrer.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .frameOptions(frame -> frame.deny())
                .httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000)))
            .exceptionHandling(exception -> exception
                .authenticationEntryPoint(authenticationEntryPoint)
                .accessDeniedHandler(accessDeniedHandler))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/health", "/actuator/health/**").permitAll()
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").hasRole("ADMIN")
                .requestMatchers("/user/inscritos/auntenticar").hasRole("ADMIN")
                .requestMatchers("/auth/login", "/auth/register", "/auth/google", "/auth/refresh",
                        "/auth/recuperar_password", "/auth/redefinir_password").permitAll()
                .requestMatchers("/public/inscritos/**").permitAll()
                .requestMatchers("/public/mensagem/**").permitAll()
                .requestMatchers("/public/contacto-mensagem").permitAll()
                .requestMatchers("/public/sobre").permitAll()
                .requestMatchers("/public/salvacao").permitAll()
                .requestMatchers("/notificacao/**").permitAll()
                // Views de mídia (contabiliza após 30s) não depende de autenticação no MVP.
                .requestMatchers(HttpMethod.POST, "/user/midia/*/view", "/user/me/midia/*/view").permitAll()
                .requestMatchers(HttpMethod.POST, "/user/me/download/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/user/actividade/*/favorito").permitAll()
                .requestMatchers(HttpMethod.GET,
                        "/user/home/**",
                        "/user/actividade",
                        "/user/actividade/*",
                        "/user/actividade/*/programacao",
                        "/user/actividade/*/comentarios",
                        "/user/actividade/*/comentariosRespostas",
                        "/user/actividade/*/inscritos",
                        "/user/actividade/galeria/*",
                        "/user/actividade/trailler/*",
                        "/user/artigo/**",
                        "/user/midia/**",
                        "/user/vistos/**",
                        "/user/comentario/**")
                .permitAll()
                .requestMatchers("/user/**").hasAnyRole("USER", "ADMIN")
                .requestMatchers("/test/**").permitAll()
                .anyRequest().authenticated())
            .authenticationProvider(authenticationProvider)
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(rlsIdentityFilter, JwtAuthenticationFilter.class);
        
        return http.build();
    }

    @Bean
    public FilterRegistrationBean<RlsIdentityFilter> rlsIdentityFilterRegistration(RlsIdentityFilter filter) {
        FilterRegistrationBean<RlsIdentityFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isBlank())
                .toList();

        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "Accept", "Origin"));
        configuration.setExposedHeaders(Arrays.asList(
                "Authorization",
                "X-Inscricao-Id",
                "Content-Disposition",
                "X-Auth-Access-Cookie-Present",
                "X-Auth-Refresh-Cookie-Present",
                "X-Auth-Cookies-Set"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userService);
        authProvider.setPasswordEncoder(passwordEncoder);
        return authProvider;
    }



    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
