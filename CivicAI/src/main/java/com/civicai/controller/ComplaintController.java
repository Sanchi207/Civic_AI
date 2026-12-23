package com.civicai.controller;

import com.civicai.entity.Complaint;
import com.civicai.service.ComplaintService;
import com.civicai.repository.UserRepository;
import com.civicai.entity.User;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@RestController
@RequestMapping("/api/complaints")
@CrossOrigin
public class ComplaintController {
    private final ComplaintService service;
    private final UserRepository users;

    public ComplaintController(ComplaintService service, UserRepository users) {
        this.service = service;
        this.users = users;
    }

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<?> create(
            @RequestParam String citizenName,
            @RequestParam String mobile,
            @RequestParam String title,
            @RequestParam(required = false, defaultValue = "") String description,
            @RequestParam(required = false, defaultValue = "OTHER") String category,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestPart(required = false) MultipartFile image,
            Authentication authentication) {
        try {
            if (citizenName.isBlank() || mobile.isBlank() || title.isBlank())
                return ResponseEntity.badRequest().body(Map.of("error", "Name, mobile and title are required."));
            Complaint c = new Complaint();
            User current = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
            c.setCitizenName(current.getFullName());
            c.setMobile(current.getMobile());
            c.setCitizenEmail(current.getEmail());
            c.setTitle(title);
            c.setDescription(description);
            c.setCategory(category);
            c.setLatitude(latitude);
            c.setLongitude(longitude);
            return ResponseEntity.status(HttpStatus.CREATED).body(service.create(c, image));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping
    public Object all() { return service.all(); }

    @GetMapping("/mine")
    public Object mine(Authentication authentication) { return service.mine(authentication.getName()); }

    @PatchMapping("/{id}/duplicate-review")
    public ResponseEntity<?> duplicateReview(@PathVariable Long id, @RequestBody Map<String,String> body) {
        try { return ResponseEntity.ok(service.reviewDuplicate(id, body.getOrDefault("decision",""))); }
        catch (Exception e) { return ResponseEntity.badRequest().body(Map.of("error",e.getMessage())); }
    }

    @GetMapping("/{id}")
    public Object one(@PathVariable Long id, Authentication authentication) {
        try {
            Complaint c = service.get(id);
            boolean admin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            if (!admin && !authentication.getName().equalsIgnoreCase(c.getCitizenEmail()))
                return ResponseEntity.status(403).body(Map.of("error","You can only view your own complaints."));
            return c;
        } catch (Exception e) { return ResponseEntity.status(404).body(Map.of("error", e.getMessage())); }
    }

    @PatchMapping("/{id}/priority")
    public ResponseEntity<?> priority(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try { return ResponseEntity.ok(service.updatePriority(id, body.getOrDefault("priority", ""))); }
        catch (Exception e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> status(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try { return ResponseEntity.ok(service.updateStatus(id, body.getOrDefault("status", ""))); }
        catch (Exception e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @GetMapping("/stats")
    public Map<String, Long> stats() {
        return Map.of(
                "total", (long) service.all().size(),
                "pending", service.countByStatus("PENDING"),
                "inProgress", service.countByStatus("IN_PROGRESS"),
                "resolved", service.countByStatus("RESOLVED"));
    }
}
