package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.request.ChangePasswordRequest;
import com.cuahang.quanao.dto.request.LoginRequest;
import com.cuahang.quanao.dto.request.RegisterRequest;
import com.cuahang.quanao.dto.request.UpdateProfileRequest;
import com.cuahang.quanao.dto.response.JwtResponse;
import com.cuahang.quanao.dto.response.UserResponse;
import com.cuahang.quanao.entity.User;

public interface AuthService {
    JwtResponse login(LoginRequest request);
    JwtResponse register(RegisterRequest request);
    User getCurrentUser();
    UserResponse getCurrentUserResponse();
    UserResponse updateProfile(UpdateProfileRequest request);
    void changePassword(ChangePasswordRequest request);
    String forgotPassword(String email);
    void resetPassword(String token, String newPassword);
}
