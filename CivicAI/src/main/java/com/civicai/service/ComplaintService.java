package com.civicai.service;

import com.civicai.entity.Complaint;
import com.civicai.repository.ComplaintRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;

@Service
public class ComplaintService {
    private final ComplaintRepository repository;
    private final IssueClassifier classifier;
    private final Path uploadDir = Paths.get("uploads").toAbsolutePath().normalize();

    public ComplaintService(ComplaintRepository repository, IssueClassifier classifier) {
        this.repository = repository;
        this.classifier = classifier;
        try { Files.createDirectories(uploadDir); }
        catch (IOException e) { throw new RuntimeException("Could not create upload directory", e); }
    }

    public Complaint create(Complaint complaint, MultipartFile image) throws IOException {
        String category = classifier.classify(
                complaint.getTitle(), complaint.getDescription(), complaint.getCategory());
        complaint.setCategory(category);
        complaint.setDepartment(classifier.departmentFor(category));

        String text = ((complaint.getTitle() == null ? "" : complaint.getTitle()) + " " +
                (complaint.getDescription() == null ? "" : complaint.getDescription())).toLowerCase();
        complaint.setPriority(
                text.contains("urgent") || text.contains("danger") || text.contains("accident")
                        ? "HIGH" : "MEDIUM");

        // Suggest duplicates only when category, GPS proximity and text similarity agree.
        Complaint bestMatch = null;
        double bestScore = 0.0;
        for (Complaint old : repository.findAll()) {
            if (old.getLatitude() == null || old.getLongitude() == null ||
                complaint.getLatitude() == null || complaint.getLongitude() == null) continue;
            if (!java.util.Objects.equals(old.getCategory(), category)) continue;
            if (distanceMeters(old.getLatitude(), old.getLongitude(),
                    complaint.getLatitude(), complaint.getLongitude()) > 100.0) continue;
            double score = textSimilarity(complaint, old);
            if (score >= 0.30 && score > bestScore) { bestScore = score; bestMatch = old; }
        }
        if (bestMatch != null) {
            complaint.setPossibleDuplicate(true);
            complaint.setDuplicateOfComplaintId(bestMatch.getId());
            complaint.setSimilarityScore(Math.round(bestScore * 1000.0) / 10.0);
            complaint.setDuplicateReviewStatus("PENDING_REVIEW");
            bestMatch.setPossibleDuplicate(true);
            if (bestMatch.getDuplicateReviewStatus() == null ||
                "NOT_REVIEWED".equals(bestMatch.getDuplicateReviewStatus()))
                bestMatch.setDuplicateReviewStatus("PENDING_REVIEW");
            repository.save(bestMatch);
        }

        if (image != null && !image.isEmpty()) {
            String contentType = image.getContentType();
            if (contentType == null || !contentType.startsWith("image/"))
                throw new IllegalArgumentException("Please upload an image file.");
            if (image.getSize() > 5 * 1024 * 1024)
                throw new IllegalArgumentException("Image must be 5 MB or smaller.");

            String original = image.getOriginalFilename() == null ? "photo" : image.getOriginalFilename();
            String extension = original.contains(".") ? original.substring(original.lastIndexOf(".")) : ".jpg";
            String filename = java.util.UUID.randomUUID() + extension.replaceAll("[^a-zA-Z0-9.]", "");
            Files.copy(image.getInputStream(), uploadDir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            complaint.setImagePath("/uploads/" + filename);
        }
        Complaint saved = repository.save(complaint);
        if (bestMatch != null) {
            bestMatch.setDuplicateOfComplaintId(saved.getId());
            bestMatch.setSimilarityScore(Math.round(bestScore * 1000.0) / 10.0);
            repository.save(bestMatch);
        }
        return saved;
    }

    public List<Complaint> all() { return repository.findAllByOrderByCreatedAtDesc(); }

    public List<Complaint> mine(String email) { return repository.findByCitizenEmailOrderByCreatedAtDesc(email); }

    public Complaint reviewDuplicate(Long id, String decision) {
        if (!List.of("CONFIRMED", "REJECTED").contains(decision))
            throw new IllegalArgumentException("Decision must be CONFIRMED or REJECTED.");
        Complaint c = get(id);
        c.setDuplicateReviewStatus(decision);
        if ("REJECTED".equals(decision)) {
            c.setPossibleDuplicate(false);
            c.setDuplicateOfComplaintId(null);
            c.setSimilarityScore(null);
        }
        return repository.save(c);
    }

    private double distanceMeters(double lat1,double lon1,double lat2,double lon2) {
        double r=6371000, p1=Math.toRadians(lat1), p2=Math.toRadians(lat2);
        double dp=Math.toRadians(lat2-lat1), dl=Math.toRadians(lon2-lon1);
        double a=Math.sin(dp/2)*Math.sin(dp/2)+Math.cos(p1)*Math.cos(p2)*Math.sin(dl/2)*Math.sin(dl/2);
        return 2*r*Math.atan2(Math.sqrt(a),Math.sqrt(1-a));
    }
    private double textSimilarity(Complaint a, Complaint b) {
        java.util.Set<String> x=tokens((a.getTitle()+" "+(a.getDescription()==null?"":a.getDescription())));
        java.util.Set<String> y=tokens((b.getTitle()+" "+(b.getDescription()==null?"":b.getDescription())));
        if(x.isEmpty()||y.isEmpty()) return 0;
        java.util.Set<String> intersection=new java.util.HashSet<>(x); intersection.retainAll(y);
        java.util.Set<String> union=new java.util.HashSet<>(x); union.addAll(y);
        return (double)intersection.size()/union.size();
    }
    private java.util.Set<String> tokens(String text) {
        return java.util.Arrays.stream(text.toLowerCase(java.util.Locale.ROOT)
            .replaceAll("[^a-z0-9 ]"," ").split("\\s+"))
            .filter(t->t.length()>2 && !java.util.Set.of("the","and","near","with","from","there","this","that","road","area").contains(t))
            .collect(java.util.stream.Collectors.toSet());
    }

    public Complaint get(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Complaint not found"));
    }

    public Complaint updateStatus(Long id, String status) {
        if (!List.of("PENDING", "IN_PROGRESS", "RESOLVED", "REJECTED").contains(status))
            throw new IllegalArgumentException("Invalid complaint status.");
        Complaint complaint = get(id);
        complaint.setStatus(status);
        return repository.save(complaint);
    }

    public Complaint updatePriority(Long id, String priority) {
        if (!List.of("LOW", "MEDIUM", "HIGH", "CRITICAL").contains(priority))
            throw new IllegalArgumentException("Invalid complaint priority.");
        Complaint complaint = get(id);
        complaint.setPriority(priority);
        return repository.save(complaint);
    }

    public long countByStatus(String status) {
        return repository.findByStatusOrderByCreatedAtDesc(status).size();
    }
}
