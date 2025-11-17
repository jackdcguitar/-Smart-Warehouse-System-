package com.warehouse.mapper;

import com.warehouse.entity.mysql.Permission;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface PermissionMapper {

    @Select("SELECT p.* FROM permissions p " +
            "INNER JOIN role_permission rp ON p.id = rp.permission_id " +
            "WHERE rp.role_id = #{roleId}")
    List<Permission> findByRoleId(Long roleId);

    @Select("SELECT * FROM permissions WHERE id = #{id}")
    Permission findById(Long id);

    @Select("SELECT * FROM permissions")
    List<Permission> findAll();

    @Insert("INSERT INTO permissions(permission_name, permission_code, resource, action, description) " +
            "VALUES(#{permissionName}, #{permissionCode}, #{resource}, #{action}, #{description})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Permission permission);

    @Delete("DELETE FROM permissions WHERE id = #{id}")
    int deleteById(Long id);
}
