package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("major_research_direction")
public class MajorResearchDirection extends BaseEntity {
    private Long schoolId;
    private Long deptId;
    private Long majorCatalogId;
    private Integer year;
    private String directionCode;
    private String researchDir;
    private Integer enrollmentNum;
    private String examType;
    private String politics;
    private String foreignLang;
    private String majorSubject1;
    private String majorSubject2;
    private String referenceBooks;
    private String remarks;
    private Integer sortOrder;
}
