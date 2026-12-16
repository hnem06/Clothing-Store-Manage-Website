package com.cuahang.quanao.repository;

import com.cuahang.quanao.entity.User;
import com.cuahang.quanao.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByRole(Role role);
    Page<User> findByFullNameContainingIgnoreCase(String name, Pageable pageable);
    long countByRole(Role role);

    /** Tìm người dùng theo tên / email / SĐT (kw đã ở dạng '%từ khóa%' chữ thường) và vai trò, trên TOÀN BỘ dữ liệu. */
    @Query("SELECT u FROM User u WHERE (:role IS NULL OR u.role = :role) AND (:kw IS NULL "
         + "OR LOWER(u.fullName) LIKE :kw OR LOWER(u.email) LIKE :kw OR u.phone LIKE :kw)")
    Page<User> search(@Param("kw") String kw, @Param("role") Role role, Pageable pageable);
}
