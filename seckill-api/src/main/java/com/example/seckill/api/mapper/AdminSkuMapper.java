package com.example.seckill.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.seckill.api.entity.SeckillSkuEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

@Mapper
public interface AdminSkuMapper extends BaseMapper<SeckillSkuEntity> {

    @Select("""
            SELECT sku_id, product_name, price, total_stock, available_stock,
                   reserved_stock, per_user_limit, enabled, created_at, updated_at
            FROM t_seckill_sku
            WHERE sku_id = #{skuId}
            FOR UPDATE
            """)
    SeckillSkuEntity selectForUpdate(@Param("skuId") long skuId);

    @Select("SELECT per_user_limit FROM t_seckill_sku WHERE sku_id = #{skuId}")
    Integer selectConfiguredLimit(@Param("skuId") long skuId);

    @Update("""
            UPDATE t_seckill_sku
            SET price = #{price}, per_user_limit = #{limit}, enabled = #{enabled},
                available_stock = available_stock + #{addStock},
                total_stock = total_stock + #{addStock}
            WHERE sku_id = #{skuId}
            """)
    int updateWithRestock(
            @Param("skuId") long skuId,
            @Param("price") BigDecimal price,
            @Param("limit") int limit,
            @Param("enabled") boolean enabled,
            @Param("addStock") int addStock
    );

    @Update("""
            UPDATE t_seckill_sku
            SET price = #{price}, per_user_limit = #{limit}, enabled = #{enabled}
            WHERE sku_id = #{skuId}
            """)
    int updateConfiguration(
            @Param("skuId") long skuId,
            @Param("price") BigDecimal price,
            @Param("limit") int limit,
            @Param("enabled") boolean enabled
    );
}
