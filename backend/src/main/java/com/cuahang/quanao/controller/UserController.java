package com.cuahang.quanao.controller;

import com.cuahang.quanao.dto.response.ApiResponse;
import com.cuahang.quanao.dto.response.UserResponse;
import com.cuahang.quanao.entity.User;
import com.cuahang.quanao.enums.Role;
import com.cuahang.quanao.repository.UserRepository;
import com.cuahang.quanao.service.impl.AuthServiceImpl; // static utility method reference
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Users", description = "Quản lý tài khoản người dùng (Admin)")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<User> users = userRepository.findAll(PageRequest.of(page, size));
        List<UserResponse> content = users.getContent().stream().map(AuthServiceImpl::toUserResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(content));
    }

    @PatchMapping("/{id}/toggle-active")
    public ResponseEntity<ApiResponse<Void>> toggleActive(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        User user = userRepository.findById(id).orElseThrow();
        boolean willLock = Boolean.TRUE.equals(user.getIsActive());
        user.setIsActive(!user.getIsActive());
        if (willLock && body != null && body.get("lockReason") != null) {
            user.setLockReason(body.get("lockReason"));
        } else if (!willLock) {
            user.setLockReason(null); // Xóa lý do khi mở khóa
        }
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật thành công", null));
    }
}
