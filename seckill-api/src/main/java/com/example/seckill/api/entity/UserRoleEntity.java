package com.example.seckill.api.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("t_user_role")
public class UserRoleEntity {
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;
    private String role;
}

