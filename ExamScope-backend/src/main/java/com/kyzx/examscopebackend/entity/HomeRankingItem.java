package com.kyzx.examscopebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("home_ranking_item")
public class HomeRankingItem extends BaseEntity {
    private String rankingType;
    private String title;
    private String subtitle;
    private String metricLabel;
    private String metricValue;
    private Long targetId;
    private Integer sortOrder;
}
