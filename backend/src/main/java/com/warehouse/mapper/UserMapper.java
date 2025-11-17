package com.warehouse.mapper;

import com.warehouse.entity.mysql.User;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface UserMapper {

    @Select("SELECT * FROM users WHERE id = #{id}")
    @Results(id = "userMap", value = {
            @Result(property = "id", column = "id"),
            @Result(property = "username", column = "username"),
            @Result(property = "password", column = "password"),
            @Result(property = "email", column = "email"),
            @Result(property = "phone", column = "phone"),
            @Result(property = "fullName", column = "full_name"),
            @Result(property = "enabled", column = "enabled"),
            @Result(property = "accountNonLocked", column = "account_non_locked"),
            @Result(property = "failedLoginAttempts", column = "failed_login_attempts"),
            @Result(property = "lastLoginAt", column = "last_login_at"),
            @Result(property = "lastLoginIp", column = "last_login_ip"),
            @Result(property = "createdAt", column = "created_at"),
            @Result(property = "updatedAt", column = "updated_at"),
            @Result(property = "createdBy", column = "created_by"),
            @Result(property = "updatedBy", column = "updated_by")
    })
    User findById(Long id);

    @Select("SELECT * FROM users WHERE username = #{username}")
    @ResultMap("userMap")
    User findByUsername(String username);

    @Select("SELECT * FROM users WHERE email = #{email}")
    @ResultMap("userMap")
    User findByEmail(String email);

    @Select("SELECT * FROM users")
    @ResultMap("userMap")
    List<User> findAll();

    @Insert("INSERT INTO users(username, password, email, phone, full_name, enabled, account_non_locked, created_by) " +
            "VALUES(#{username}, #{password}, #{email}, #{phone}, #{fullName}, #{enabled}, #{accountNonLocked}, #{createdBy})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);

    @Update("UPDATE users SET password = #{password}, email = #{email}, phone = #{phone}, " +
            "full_name = #{fullName}, enabled = #{enabled}, account_non_locked = #{accountNonLocked}, " +
            "updated_by = #{updatedBy} WHERE id = #{id}")
    int update(User user);

    @Update("UPDATE users SET failed_login_attempts = #{attempts} WHERE id = #{userId}")
    int updateFailedLoginAttempts(@Param("userId") Long userId, @Param("attempts") Integer attempts);

    @Update("UPDATE users SET last_login_at = #{lastLoginAt}, last_login_ip = #{lastLoginIp}, " +
            "failed_login_attempts = 0 WHERE id = #{id}")
    int updateLastLogin(User user);

    @Delete("DELETE FROM users WHERE id = #{id}")
    int deleteById(Long id);
}
