package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("school_notice")
public class SchoolNotice extends BaseEntity {
    private Long schoolId;
    private String title;
    private String summary;
    private String content;
    private LocalDate publishTime;
    private Integer sortOrder;
}
