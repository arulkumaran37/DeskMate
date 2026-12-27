package com.deskmate.repository;

import com.deskmate.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    @Query("SELECT u FROM User u JOIN FETCH u.company WHERE u.email = :email")
    Optional<User> findByEmailWithCompany(@Param("email") String email);

    @Query("SELECT u FROM User u JOIN FETCH u.company WHERE u.id = :id")
    Optional<User> findByIdWithCompany(@Param("id") Long id);

    List<User> findByCompanyIdOrderByCreatedAtDescIdDesc(Long companyId);

    Optional<User> findByIdAndCompanyId(Long id, Long companyId);
}
