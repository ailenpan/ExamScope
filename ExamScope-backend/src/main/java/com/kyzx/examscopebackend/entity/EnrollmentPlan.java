package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("enrollment_plan")
public class EnrollmentPlan extends BaseEntity {
    private Long schoolId;
    private Long deptId;
    private Long majorCatalogId;
    private Long researchDirectionId;
    private Integer year;
    private Integer planTotal;
    private Integer recommendExemptNum;
    private Integer unifiedExamNum;
    private String studyType;
    private BigDecimal durationYears;
    private BigDecimal tuition;
    private String remarks;
}
