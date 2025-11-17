package com.warehouse.mapper;

import com.warehouse.entity.mysql.Role;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface RoleMapper {

    @Select("SELECT r.* FROM roles r " +
            "INNER JOIN user_role ur ON r.id = ur.role_id " +
            "WHERE ur.user_id = #{userId}")
    @Results(id = "roleMap", value = {
            @Result(property = "id", column = "id"),
            @Result(property = "roleName", column = "role_name"),
            @Result(property = "roleCode", column = "role_code"),
            @Result(property = "description", column = "description"),
            @Result(property = "enabled", column = "enabled"),
            @Result(property = "createdAt", column = "created_at"),
            @Result(property = "updatedAt", column = "updated_at"),
            @Result(property = "permissions", column = "id",
                    many = @Many(select = "com.warehouse.mapper.PermissionMapper.findByRoleId"))
    })
    List<Role> findRolesByUserId(Long userId);

    @Select("SELECT * FROM roles WHERE id = #{id}")
    @ResultMap("roleMap")
    Role findById(Long id);

    @Select("SELECT * FROM roles")
    @ResultMap("roleMap")
    List<Role> findAll();

    @Insert("INSERT INTO roles(role_name, role_code, description, enabled) " +
            "VALUES(#{roleName}, #{roleCode}, #{description}, #{enabled})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Role role);

    @Update("UPDATE roles SET role_name = #{roleName}, description = #{description}, enabled = #{enabled} WHERE id = #{id}")
    int update(Role role);

    @Delete("DELETE FROM roles WHERE id = #{id}")
    int deleteById(Long id);
}
