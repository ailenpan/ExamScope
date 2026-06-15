package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("major_catalog")
public class MajorCatalog extends BaseEntity {
    private Integer year;
    private Long schoolId;
    private Long deptId;
    private Long majorDictionaryId;
    private String majorCode;
    private String majorName;
    private String majorDirection;
    private String studyType;
    private String researchDir;
    private Integer enrollmentNum;
    private String examType;
    private String politics;
    private String foreignLang;
    private String majorSubject1;
    private String majorSubject2;
    private Integer militaryPlan;
    private Integer minorityPlan;
    private String referenceBooks;
    private String remarks;
}
