package com.example.seckill.api.mapper.row;

import com.example.seckill.common.dto.UserProfile;
import lombok.Data;

@Data
public class UserAccountRow {
    private Long id;
    private String username;
    private String passwordHash;
    private String displayName;
    private String role;

    public UserProfile toProfile() {
        return new UserProfile(id, username, displayName, role);
    }
}

