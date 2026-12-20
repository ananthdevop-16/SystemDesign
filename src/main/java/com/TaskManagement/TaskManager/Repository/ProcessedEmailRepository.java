package com.TaskManagement.TaskManager.Repository;

import com.TaskManagement.TaskManager.Model.ProcessedEmail;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProcessedEmailRepository
        extends JpaRepository<ProcessedEmail, String> {
}