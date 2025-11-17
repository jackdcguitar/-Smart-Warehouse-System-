package com.warehouse.mapper;

import com.warehouse.entity.mysql.Location;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface LocationMapper {

    @Select("SELECT * FROM locations WHERE id = #{id}")
    Location findById(Long id);

    @Select("SELECT * FROM locations WHERE location_code = #{locationCode}")
    Location findByLocationCode(String locationCode);

    @Select("SELECT * FROM locations WHERE warehouse_id = #{warehouseId} AND active = true")
    List<Location> findByWarehouseId(Long warehouseId);

    @Select("SELECT * FROM locations")
    List<Location> findAll();

    @Insert("INSERT INTO locations(warehouse_id, location_code, zone, aisle, rack, level, position, capacity, occupied, active) " +
            "VALUES(#{warehouseId}, #{locationCode}, #{zone}, #{aisle}, #{rack}, #{level}, #{position}, #{capacity}, #{occupied}, #{active})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Location location);

    @Update("UPDATE locations SET zone = #{zone}, aisle = #{aisle}, rack = #{rack}, level = #{level}, " +
            "position = #{position}, capacity = #{capacity}, occupied = #{occupied}, active = #{active} WHERE id = #{id}")
    int update(Location location);

    @Delete("DELETE FROM locations WHERE id = #{id}")
    int deleteById(Long id);
}
