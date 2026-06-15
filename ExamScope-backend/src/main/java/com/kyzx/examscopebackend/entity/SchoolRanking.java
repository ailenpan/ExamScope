package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("school_ranking")
public class SchoolRanking extends BaseEntity {
    private Long schoolId;
    private String rankingName;
    private String rankingValue;
    private Integer rankingYear;
    private Integer sortOrder;
}
