package com.cuahang.quanao.repository;

import com.cuahang.quanao.entity.User;
import com.cuahang.quanao.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByRole(Role role);
    Page<User> findByFullNameContainingIgnoreCase(String name, Pageable pageable);
    long countByRole(Role role);
}
