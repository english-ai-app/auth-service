package com.EnglishApp.auth_service.repo;

import com.EnglishApp.auth_service.domain.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    @Query("""
            select u from User u
            where :keyword is null
                or lower(u.email) like lower(concat('%', :keyword, '%'))
                or lower(u.username) like lower(concat('%', :keyword, '%'))
                or lower(coalesce(u.displayName, '')) like lower(concat('%', :keyword, '%'))
            """)
    Page<User> searchForAdmin(@Param("keyword") String keyword, Pageable pageable);
}
