package com.github.cjfwls2639.fastingtracker.repository;

import com.github.cjfwls2639.fastingtracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByEmail(String email);
}
