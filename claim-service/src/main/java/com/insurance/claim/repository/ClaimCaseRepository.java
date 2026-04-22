package com.insurance.claim.repository;

import com.insurance.claim.entity.ClaimCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClaimCaseRepository extends JpaRepository<ClaimCase, Long> {

    List<ClaimCase> findByUserIdOrderByCreatedAtDesc(Long userId);
}
