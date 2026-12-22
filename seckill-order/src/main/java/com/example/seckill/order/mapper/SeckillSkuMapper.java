package com.example.seckill.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.seckill.order.entity.SeckillSkuEntity;
import com.example.seckill.order.repository.CacheSkuRow;
import com.example.seckill.order.repository.SkuRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface SeckillSkuMapper extends BaseMapper<SeckillSkuEntity> {

    @Select("""
            SELECT s.sku_id, s.product_name,
                   COALESCE(d.subtitle, '限时特惠，品质精选') AS subtitle,
                   COALESCE(d.category, '精选好物') AS category,
                   s.price,
                   COALESCE(d.original_price, s.price) AS original_price,
                   s.total_stock, s.available_stock, s.per_user_limit, s.enabled,
                   COALESCE(d.image_code, 'gift') AS image_code,
                   COALESCE(d.accent_color, '#ff6b4a') AS accent_color,
                   COALESCE(d.tag, '限时秒杀') AS tag
            FROM t_seckill_sku s
            LEFT JOIN t_seckill_product_detail d ON d.sku_id = s.sku_id
            ORDER BY s.sku_id
            """)
    List<CacheSkuRow> selectAllForCache();

    @Select("""
            SELECT sku_id, price, available_stock, per_user_limit, enabled
            FROM t_seckill_sku
            WHERE sku_id = #{skuId}
            FOR UPDATE
            """)
    SkuRow selectSkuForUpdate(@Param("skuId") long skuId);

    @Update("""
            UPDATE t_seckill_sku
            SET available_stock = available_stock - #{quantity},
                reserved_stock = reserved_stock + #{quantity}
            WHERE sku_id = #{skuId} AND enabled = 1 AND available_stock >= #{quantity}
            """)
    int deductStock(@Param("skuId") long skuId, @Param("quantity") int quantity);

    @Update("""
            UPDATE t_seckill_sku
            SET available_stock = available_stock + #{quantity},
                reserved_stock = reserved_stock - #{quantity}
            WHERE sku_id = #{skuId} AND reserved_stock >= #{quantity}
            """)
    int restoreReservedStock(@Param("skuId") long skuId, @Param("quantity") int quantity);

    @Update("""
            UPDATE t_seckill_sku
            SET reserved_stock = reserved_stock - #{quantity}
            WHERE sku_id = #{skuId} AND reserved_stock >= #{quantity}
            """)
    int settleReservedStock(@Param("skuId") long skuId, @Param("quantity") int quantity);
}

