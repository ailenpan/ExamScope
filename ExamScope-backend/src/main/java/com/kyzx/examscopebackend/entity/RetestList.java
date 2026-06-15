package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("retest_list")
public class RetestList extends BaseEntity {
    private Long schoolId;
    private Long majorCatalogId;
    private Long researchDirectionId;
    private String candidateNo;
    private String candidateName;
    private BigDecimal politicsMgt;
    private BigDecimal foreignLang;
    private BigDecimal majorSubject1;
    private BigDecimal majorSubject2;
    private BigDecimal preliminaryScore;
    private String specialPlan;
    private String remarks;
}
