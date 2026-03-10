package com.allia.care.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import com.allia.care.common.Role;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.core.convert.converter.Converter;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;

@Configuration
@EnableMethodSecurity
@PropertySource("classpath:rbac.properties")
public class SecurityConfig {

    @Value("${rbac.doctor.username}")
    private String doctorUsername;
    @Value("${rbac.doctor.password}")
    private String doctorPassword;
    @Value("${rbac.nurse.username}")
    private String nurseUsername;
    @Value("${rbac.nurse.password}")
    private String nursePassword;
    @Value("${rbac.pharmacist.username}")
    private String pharmacistUsername;
    @Value("${rbac.pharmacist.password}")
    private String pharmacistPassword;
    @Value("${rbac.admin.username}")
    private String adminUsername;
    @Value("${rbac.admin.password}")
    private String adminPassword;
    @Value("${security.oauth2.enabled:false}")
    private boolean oauth2Enabled;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/health", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults());
        if (oauth2Enabled) {
            http.oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        }

        return http.build();
    }

    @Bean
    @ConditionalOnProperty(name = "security.oauth2.enabled", havingValue = "true")
    JwtDecoder jwtDecoder(@Value("${security.oauth2.jwt.secret}") String secret) {
        SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return NimbusJwtDecoder.withSecretKey(key).build();
    }

    @Bean
    @ConditionalOnProperty(name = "security.oauth2.enabled", havingValue = "true")
    Converter<Jwt, JwtAuthenticationToken> jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter scopeConverter = new JwtGrantedAuthoritiesConverter();
        scopeConverter.setAuthorityPrefix("SCOPE_");
        scopeConverter.setAuthoritiesClaimName("scope");

        return jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>(scopeConverter.convert(jwt));
            Object rolesClaim = jwt.getClaim("roles");
            if (rolesClaim instanceof Collection<?> roles) {
                for (Object role : roles) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                }
            }
            return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
        };
    }

    @Bean
    @ConditionalOnProperty(name = "security.auth.source", havingValue = "in-memory", matchIfMissing = true)
    UserDetailsService inMemoryUserDetailsService(PasswordEncoder encoder) {
        UserDetails doctor = User.withUsername(doctorUsername)
            .password(encoder.encode(doctorPassword))
            .roles(Role.DOCTOR.name())
            .build();
        UserDetails nurse = User.withUsername(nurseUsername)
            .password(encoder.encode(nursePassword))
            .roles(Role.NURSE.name())
            .build();
        UserDetails pharmacist = User.withUsername(pharmacistUsername)
            .password(encoder.encode(pharmacistPassword))
            .roles(Role.PHARMACIST.name())
            .build();
        UserDetails admin = User.withUsername(adminUsername)
            .password(encoder.encode(adminPassword))
            .roles(Role.ADMIN.name())
            .build();

        return new InMemoryUserDetailsManager(doctor, nurse, pharmacist, admin);
    }

    @Bean
    @ConditionalOnProperty(name = "security.auth.source", havingValue = "db")
    UserDetailsService dbUserDetailsService(JdbcTemplate jdbcTemplate) {
        return new DbUserDetailsService(jdbcTemplate);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
