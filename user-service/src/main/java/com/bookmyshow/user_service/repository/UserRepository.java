package com.bookmyshow.user_service.repository;

//import com.bookmyshow.userservice.entity.User;
//import org.springframework.data.jpa.repository.JpaRepository;
//import java.util.Optional;

import com.bookmyshow.user_service.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);
}