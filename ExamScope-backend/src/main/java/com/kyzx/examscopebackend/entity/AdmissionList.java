package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("admission_list")
public class AdmissionList extends BaseEntity {
    private Long schoolId;
    private Long majorCatalogId;
    private Long researchDirectionId;
    private String candidateNo;
    private String candidateName;
    private BigDecimal preliminaryScore;
    private String specialPlan;
    private String remarks;
    private String candidateType;
}
