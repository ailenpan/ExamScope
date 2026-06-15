package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("first_choice_stats")
public class FirstChoiceStats extends BaseEntity {
    private Long majorCatalogId;
    private Long researchDirectionId;
    private Integer applyCount;
    private Integer firstChoiceNum;
    private Integer adjustmentNum;
    private BigDecimal maxScore;
    private BigDecimal minScore;
    private BigDecimal avgScore;
    private String remarks;
}
