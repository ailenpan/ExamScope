package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("school_media")
public class SchoolMedia extends BaseEntity {
    private Long schoolId;
    private String mediaType;
    private String mediaUrl;
    private String coverUrl;
    private String title;
    private Integer sortOrder;
}
