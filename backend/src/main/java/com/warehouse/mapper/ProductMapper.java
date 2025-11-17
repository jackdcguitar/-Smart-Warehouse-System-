package com.warehouse.mapper;

import com.warehouse.entity.mysql.Product;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface ProductMapper {

    @Select("SELECT * FROM products WHERE id = #{id}")
    Product findById(Long id);

    @Select("SELECT * FROM products WHERE product_code = #{productCode}")
    Product findByProductCode(String productCode);

    @Select("SELECT * FROM products WHERE active = true")
    List<Product> findAllActive();

    @Select("SELECT * FROM products")
    List<Product> findAll();

    @Insert("INSERT INTO products(product_code, product_name, category, specification, unit, weight, volume, " +
            "min_stock_level, max_stock_level, active, created_by) " +
            "VALUES(#{productCode}, #{productName}, #{category}, #{specification}, #{unit}, #{weight}, #{volume}, " +
            "#{minStockLevel}, #{maxStockLevel}, #{active}, #{createdBy})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Product product);

    @Update("UPDATE products SET product_name = #{productName}, category = #{category}, " +
            "specification = #{specification}, unit = #{unit}, weight = #{weight}, volume = #{volume}, " +
            "min_stock_level = #{minStockLevel}, max_stock_level = #{maxStockLevel}, " +
            "active = #{active}, updated_by = #{updatedBy} WHERE id = #{id}")
    int update(Product product);

    @Delete("DELETE FROM products WHERE id = #{id}")
    int deleteById(Long id);
}
