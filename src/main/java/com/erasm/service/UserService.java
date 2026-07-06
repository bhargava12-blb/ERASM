package com.erasm.service;

import com.erasm.dto.request.AssignRoleRequest;
import com.erasm.dto.request.ChangePasswordRequest;
import com.erasm.dto.request.UpdateUserRequest;
import com.erasm.dto.response.UserResponse;
import java.util.List;

public interface UserService {

    List<UserResponse> getAllUsers();

    UserResponse getUserById(Long id);

    UserResponse updateUser(Long id, UpdateUserRequest request);

    void deleteUser(Long id);

    UserResponse assignRole(Long id, AssignRoleRequest request);

    void changePassword(Long id, ChangePasswordRequest request);
}
