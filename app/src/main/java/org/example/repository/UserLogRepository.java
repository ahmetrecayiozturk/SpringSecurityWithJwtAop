package org.example.repository;

import org.example.model.Role;
import org.example.model.UserLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserLogRepository extends JpaRepository<UserLog, Long> {

}