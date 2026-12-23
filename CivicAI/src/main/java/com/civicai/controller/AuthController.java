package com.civicai.controller;
import com.civicai.entity.User;
import com.civicai.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
 private final UserRepository users; private final PasswordEncoder encoder;
 private final AuthenticationManager authManager; private final SecurityContextRepository contexts;
 public AuthController(UserRepository u,PasswordEncoder e,AuthenticationManager a,SecurityContextRepository c){users=u;encoder=e;authManager=a;contexts=c;}
 @PostMapping("/signup") public ResponseEntity<?> signup(@RequestBody Map<String,String> b){
  String name=val(b,"fullName"),email=val(b,"email").toLowerCase(),mobile=val(b,"mobile"),pass=val(b,"password");
  if(name.isBlank()||email.isBlank()||mobile.isBlank()||pass.length()<8) return ResponseEntity.badRequest().body(Map.of("error","Enter all fields. Password must be at least 8 characters."));
  if(users.existsByEmailIgnoreCase(email)) return ResponseEntity.badRequest().body(Map.of("error","An account with this email already exists."));
  User u=new User();u.setFullName(name);u.setEmail(email);u.setMobile(mobile);u.setPassword(encoder.encode(pass));u.setRole("CITIZEN");users.save(u);
  return ResponseEntity.status(201).body(Map.of("message","Account created. Please log in."));
 }
 @PostMapping("/login") public ResponseEntity<?> login(@RequestBody Map<String,String> b,HttpServletRequest req,HttpServletResponse response){
  try {
   Authentication auth=authManager.authenticate(new UsernamePasswordAuthenticationToken(val(b,"email").toLowerCase(),val(b,"password")));
   SecurityContext ctx=SecurityContextHolder.createEmptyContext();ctx.setAuthentication(auth);SecurityContextHolder.setContext(ctx);contexts.saveContext(ctx,req,response);
   User u=users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
   return ResponseEntity.ok(Map.of("role",u.getRole(),"redirect",u.getRole().equals("ADMIN")?"/admin.html":"/"));
  } catch(AuthenticationException ex){return ResponseEntity.status(401).body(Map.of("error","Invalid email or password."));}
 }
 @GetMapping("/me") public ResponseEntity<?> me(Authentication auth){
  if(auth==null || !auth.isAuthenticated() ||
     auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)
   return ResponseEntity.status(401).build();
  User u=users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
  return ResponseEntity.ok(Map.of("id",u.getId(),"fullName",u.getFullName(),"email",u.getEmail(),"mobile",u.getMobile(),"role",u.getRole()));
 }
 @PostMapping("/logout") public Map<String,String> logout(HttpServletRequest req){SecurityContextHolder.clearContext();HttpSession s=req.getSession(false);if(s!=null)s.invalidate();return Map.of("message","Logged out");}
 private String val(Map<String,String>b,String k){return b.getOrDefault(k,"").trim();}
}
