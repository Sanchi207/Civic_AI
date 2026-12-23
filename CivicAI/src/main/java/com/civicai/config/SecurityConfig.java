package com.civicai.config;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.*;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import com.civicai.repository.UserRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
@Configuration
public class SecurityConfig {
 @Bean UserDetailsService userDetailsService(UserRepository users){ return email -> users.findByEmailIgnoreCase(email).map(u -> org.springframework.security.core.userdetails.User.withUsername(u.getEmail()).password(u.getPassword()).roles(u.getRole()).build()).orElseThrow(()->new UsernameNotFoundException("User not found"));}
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean AuthenticationManager authenticationManager(AuthenticationConfiguration c) throws Exception{return c.getAuthenticationManager();}
 @Bean SecurityContextRepository securityContextRepository(){return new HttpSessionSecurityContextRepository();}
 @Bean SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
  return http.csrf(csrf->csrf.disable())
   .authorizeHttpRequests(a->a
    .requestMatchers("/","/index.html","/login.html","/signup.html","/css/**","/js/**","/uploads/**","/api/auth/**","/error").permitAll()
    .requestMatchers(org.springframework.http.HttpMethod.GET,"/api/complaints/stats","/api/complaints").hasRole("ADMIN")
    .requestMatchers(org.springframework.http.HttpMethod.POST,"/api/complaints").hasRole("CITIZEN")
    .requestMatchers("/api/complaints/*/status","/api/complaints/*/duplicate-review","/api/complaints/*/priority").hasRole("ADMIN")
    .requestMatchers("/api/complaints/mine").hasRole("CITIZEN")
    .requestMatchers("/api/complaints/**").authenticated()
    .anyRequest().permitAll())
   .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->res.sendError(401,"Please log in"))
    .accessDeniedHandler((req,res,ex)->res.sendError(403,"Access denied")))
   .build();
 }
}
