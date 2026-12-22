package com.example.seckill.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.seckill.api.entity.UserEntity;
import com.example.seckill.api.mapper.row.UserAccountRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AuthMapper extends BaseMapper<UserEntity> {

    @Select("""
            SELECT u.id, u.username, u.password_hash, u.display_name, COALESCE(r.role, 'USER') AS role
            FROM t_user u
            LEFT JOIN t_user_role r ON r.user_id = u.id
            WHERE u.username = #{username}
            LIMIT 1
            """)
    UserAccountRow selectAccountByUsername(@Param("username") String username);

    @Select("""
            SELECT u.id, u.username, u.display_name, COALESCE(r.role, 'USER') AS role
            FROM t_user u
            LEFT JOIN t_user_role r ON r.user_id = u.id
            WHERE u.id = #{userId}
            LIMIT 1
            """)
    UserAccountRow selectAccountById(@Param("userId") long userId);
}

