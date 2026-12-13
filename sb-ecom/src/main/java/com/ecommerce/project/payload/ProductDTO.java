package com.ecommerce.project.payload;

import com.ecommerce.project.model.ProductCondition;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductDTO {
    private Long productId;
    private String publicId;
    private String productName;
    private String image;
    private String description;
    private Integer quantity;
    private Integer availableStock;
    private BigDecimal price;
    private BigDecimal discount;
    private BigDecimal specialPrice;
    private ProductCondition condition;
    private Boolean active;
    private Boolean featured;
    private String moderationReason;
    private Long categoryId;
    private String categoryName;
    private String storeId;
    private String storeName;
    private String storeCity;
    private String sellerUsername;
    private Long acceptedOfferId;
}
