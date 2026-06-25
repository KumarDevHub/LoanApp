package com.loanorigination.core.repository;

import com.loanorigination.core.entity.LoanApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LoanApplicationRepository extends JpaRepository<LoanApplication, String> {

    List<LoanApplication> findByUserIdOrderByCreatedAtDesc(String userId);

    List<LoanApplication> findByStatus(String status);
}
