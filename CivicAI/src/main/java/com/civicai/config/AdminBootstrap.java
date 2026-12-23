package com.civicai.config;
import com.civicai.entity.User;
import com.civicai.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
@Configuration
public class AdminBootstrap {
 @Bean CommandLineRunner createInitialAdmin(UserRepository users, PasswordEncoder encoder,
  @Value("${civicai.admin.email:admin@civicai.local}") String email,
  @Value("${civicai.admin.password:ChangeMe123!}") String password) {
  return args -> { if(!users.existsByEmailIgnoreCase(email)) {
   User u=new User(); u.setFullName("CivicAI Administrator"); u.setEmail(email);
   u.setMobile("0000000000"); u.setPassword(encoder.encode(password)); u.setRole("ADMIN"); users.save(u);
  }};
 }
}
