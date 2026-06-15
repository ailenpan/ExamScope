package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("adjustment_notice")
public class AdjustmentNotice extends BaseEntity {
    private Long schoolId;
    private Long majorCatalogId;
    private Long researchDirectionId;
    private String title;
    private String content;
    private Integer quota;
    private BigDecimal minScore;
    private String studyType;
    private Integer published;
    private Integer sortOrder;
}
