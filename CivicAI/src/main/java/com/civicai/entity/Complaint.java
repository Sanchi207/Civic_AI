package com.civicai.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "complaints")
public class Complaint {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String citizenName;

    @Column(nullable = false)
    private String mobile;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    private String category;
    private String department;
    private String imagePath;
    private Double latitude;
    private Double longitude;
    private String priority;
    private String status;
    private boolean possibleDuplicate;
    private Long duplicateOfComplaintId;
    private Double similarityScore;
    private String duplicateReviewStatus = "NOT_REVIEWED";
    private String citizenEmail;

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (status == null) status = "PENDING";
        if (priority == null) priority = "MEDIUM";
    }

    public boolean isPossibleDuplicate() { return possibleDuplicate; }
    public void setPossibleDuplicate(boolean v) { possibleDuplicate = v; }
    public Long getDuplicateOfComplaintId() { return duplicateOfComplaintId; }
    public void setDuplicateOfComplaintId(Long v) { duplicateOfComplaintId = v; }
    public Double getSimilarityScore() { return similarityScore; }
    public void setSimilarityScore(Double v) { similarityScore = v; }
    public String getDuplicateReviewStatus() { return duplicateReviewStatus; }
    public void setDuplicateReviewStatus(String v) { duplicateReviewStatus = v; }
    public String getCitizenEmail() { return citizenEmail; }
    public void setCitizenEmail(String v) { citizenEmail = v; }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCitizenName() { return citizenName; }
    public void setCitizenName(String citizenName) { this.citizenName = citizenName; }
    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
