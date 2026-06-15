package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("school_subject")
public class SchoolSubject extends BaseEntity {
    private Long schoolId;
    private String degreeType;
    private String subjectCode;
    private String subjectName;
    private String evaluation;
    private String doctoralFlag;
    private Integer sortOrder;
}
