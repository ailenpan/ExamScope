package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("major_score_line")
public class MajorScoreLine extends BaseEntity {
    private Long schoolId;
    private Long deptId;
    private Long majorCatalogId;
    private Long researchDirectionId;
    private Integer year;
    private BigDecimal totalScore;
    private BigDecimal politicsScore;
    private BigDecimal foreignLangScore;
    private BigDecimal majorSubject1Score;
    private BigDecimal majorSubject2Score;
    private String scoreType;
    private String remarks;
}
