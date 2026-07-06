package com.erasm.mapper;

import com.erasm.dto.response.UserResponse;
import com.erasm.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        if (user == null) {
            return null;
        }
        UserResponse response = new UserResponse();
        response.setId(user.getId());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole() != null ? user.getRole().getName().name() : null);
        response.setEnabled(user.isEnabled());
        response.setCreatedDate(user.getCreatedDate());
        return response;
    }
}
