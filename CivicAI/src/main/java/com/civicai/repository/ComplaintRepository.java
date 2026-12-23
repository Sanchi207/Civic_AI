package com.civicai.repository;

import com.civicai.entity.Complaint;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findAllByOrderByCreatedAtDesc();
    List<Complaint> findByStatusOrderByCreatedAtDesc(String status);
    List<Complaint> findByDepartmentOrderByCreatedAtDesc(String department);
    List<Complaint> findByCitizenEmailOrderByCreatedAtDesc(String email);
}
