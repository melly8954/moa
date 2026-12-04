package com.moa.api.repository.jpa.user;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.moa.api.entity.user.UserEmail;

public interface UserEmailRepository extends JpaRepository<UserEmail, Long> {

	Optional<UserEmail> findByEmail(String email);
}
