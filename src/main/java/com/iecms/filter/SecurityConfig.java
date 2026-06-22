package com.iecms.filter;

import com.iecms.utils.security.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity

public class SecurityConfig {
        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

        @Bean
        public AuthenticationProvider authenticationProvider(
                CustomUserDetailsService userDetailsService,
                PasswordEncoder passwordEncoder) {

                return new CustomAuthenticationProvider(userDetailsService, passwordEncoder);
        }

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http,
                        CustomAuthenticationSuccessHandler successHandler,
                        CustomAccessDeniedHandler accessDeniedHandler,
                        CustomAuthenticationFailureHandler failureHandler) throws Exception {
                http
                                // Authorize requests
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers("/css/**", "/js/**", "/images/**").permitAll()
                                                .requestMatchers("/login", "/forgot-password", "/verify-otp", "/reset-password", "/error").permitAll()
                                                .requestMatchers("/admin/**").hasAuthority("ADMIN")
                                                .requestMatchers("/manager/**").hasAuthority("MANAGER")
                                                .requestMatchers("/staff/**").hasAuthority("STAFF")
                                                .requestMatchers("/coordinator/**").hasAuthority("COORDINATOR")
                                                .anyRequest().authenticated()

                                )

                                // Login Config
                                .formLogin(form -> form
                                                .loginPage("/login")
                                                .loginProcessingUrl("/login")
                                                .successHandler(successHandler)
                                                .failureHandler(failureHandler)
                                                .permitAll())

                                // Logout Config
                                .logout(logout -> logout
                                                .logoutUrl("/logout")
                                                .logoutSuccessUrl("/login?logout=true")
                                                .invalidateHttpSession(true)
                                                .clearAuthentication(true)
                                                .deleteCookies("JSESSIONID")
                                                .permitAll())

                                // Exception handling(403)
                                .exceptionHandling(exception -> exception
                                                .accessDeniedHandler(accessDeniedHandler));
                return http.build();
        }

}
