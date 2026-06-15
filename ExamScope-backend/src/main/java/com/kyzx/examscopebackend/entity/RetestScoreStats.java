package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("retest_score_stats")
public class RetestScoreStats extends BaseEntity {
    private Long majorCatalogId;
    private Long researchDirectionId;
    private Integer retestPeopleCount;
    private BigDecimal avgPoliticsMgt;
    private BigDecimal avgForeignLang;
    private BigDecimal avgMajorSubject1;
    private BigDecimal avgMajorSubject2;
    private BigDecimal maxScore;
    private BigDecimal minScore;
    private String remarks;
}
