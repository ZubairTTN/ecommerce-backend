package com.zubair.ecommerce.repository.projection;

import java.math.BigDecimal;

public interface PriceRangeProjection {

    BigDecimal getMinPrice();

    BigDecimal getMaxPrice();
}