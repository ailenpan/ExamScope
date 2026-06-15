package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("adjustment_stats")
public class AdjustmentStats extends BaseEntity {
    private Long majorCatalogId;
    private Long researchDirectionId;
    private Integer adjAdmissionNum;
    private BigDecimal adjMaxScore;
    private BigDecimal adjMinScore;
    private BigDecimal adjAvgScore;
    private String remarks;
}
