package com.inkstone.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.inkstone.product.domain.Product;
import org.apache.ibatis.annotations.Mapper;

/** {@code prd_product} 数据访问。 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {}
