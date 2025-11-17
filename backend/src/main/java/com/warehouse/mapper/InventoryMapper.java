package com.warehouse.mapper;

import com.warehouse.entity.mysql.Inventory;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface InventoryMapper {

    @Select("SELECT * FROM inventory WHERE id = #{id}")
    Inventory findById(Long id);

    @Select("SELECT * FROM inventory WHERE product_id = #{productId} AND location_id = #{locationId} AND batch_number = #{batchNumber}")
    Inventory findByProductLocationBatch(@Param("productId") Long productId,
                                        @Param("locationId") Long locationId,
                                        @Param("batchNumber") String batchNumber);

    @Select("SELECT * FROM inventory WHERE product_id = #{productId}")
    List<Inventory> findByProductId(Long productId);

    @Select("SELECT * FROM inventory WHERE location_id = #{locationId}")
    List<Inventory> findByLocationId(Long locationId);

    @Select("SELECT * FROM inventory WHERE product_id = #{productId} AND location_id = #{locationId} FOR UPDATE")
    Inventory selectForUpdate(@Param("productId") Long productId, @Param("locationId") Long locationId);

    @Select("SELECT * FROM inventory")
    List<Inventory> findAll();

    @Insert("INSERT INTO inventory(product_id, location_id, quantity, reserved_quantity, batch_number, " +
            "manufacture_date, expiry_date, last_inbound_at) " +
            "VALUES(#{productId}, #{locationId}, #{quantity}, #{reservedQuantity}, #{batchNumber}, " +
            "#{manufactureDate}, #{expiryDate}, #{lastInboundAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Inventory inventory);

    @Update("UPDATE inventory SET quantity = #{quantity}, reserved_quantity = #{reservedQuantity}, " +
            "batch_number = #{batchNumber}, manufacture_date = #{manufactureDate}, expiry_date = #{expiryDate}, " +
            "last_inbound_at = #{lastInboundAt}, last_outbound_at = #{lastOutboundAt}, " +
            "last_stocktaking_at = #{lastStocktakingAt} WHERE id = #{id}")
    int update(Inventory inventory);

    @Delete("DELETE FROM inventory WHERE id = #{id}")
    int deleteById(Long id);
}
