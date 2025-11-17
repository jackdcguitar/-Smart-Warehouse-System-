package com.warehouse.mapper;

import com.warehouse.entity.mysql.Warehouse;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface WarehouseMapper {

    @Select("SELECT * FROM warehouses WHERE id = #{id}")
    Warehouse findById(Long id);

    @Select("SELECT * FROM warehouses WHERE warehouse_code = #{warehouseCode}")
    Warehouse findByWarehouseCode(String warehouseCode);

    @Select("SELECT * FROM warehouses WHERE active = true")
    List<Warehouse> findAllActive();

    @Select("SELECT * FROM warehouses")
    List<Warehouse> findAll();

    @Insert("INSERT INTO warehouses(warehouse_code, warehouse_name, address, contact_person, contact_phone, " +
            "total_capacity, used_capacity, active) " +
            "VALUES(#{warehouseCode}, #{warehouseName}, #{address}, #{contactPerson}, #{contactPhone}, " +
            "#{totalCapacity}, #{usedCapacity}, #{active})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Warehouse warehouse);

    @Update("UPDATE warehouses SET warehouse_name = #{warehouseName}, address = #{address}, " +
            "contact_person = #{contactPerson}, contact_phone = #{contactPhone}, " +
            "total_capacity = #{totalCapacity}, used_capacity = #{usedCapacity}, active = #{active} WHERE id = #{id}")
    int update(Warehouse warehouse);

    @Delete("DELETE FROM warehouses WHERE id = #{id}")
    int deleteById(Long id);
}
