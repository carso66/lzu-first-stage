package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 库存请求记录，通过主键防止重复编号。 */
@Data
@TableName("stock_deduction")
public class StockDeductionPO {
    @TableId(type = IdType.INPUT)
    private String deductRequestId;
    private Long skuId;
    private Integer quantity;
    private Long accountId;
    private Long buyerId;
    private String status;
    private Long createdAt;
    private Long updatedAt;
}
