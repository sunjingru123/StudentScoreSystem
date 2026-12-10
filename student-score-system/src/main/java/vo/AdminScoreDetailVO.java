package com.student.studentscoresystem.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class AdminScoreDetailVO {

    /**
     * 成绩记录ID
     */
    private Long id;

    /**
     * 学生ID
     */
    private Long studentId;

    /**
     * 学生姓名
     */
    private String studentName;

    /**
     * 学号
     */
    private String studentNo;

    /**
     * 班级
     */
    private String className;

    /**
     * 评分项目名称
     */
    private String ruleName;

    /**
     * 分数
     */
    private BigDecimal score;

    /**
     * 来源类型
     */
    private String sourceType;

    private String sourceName;

    /**
     * 来源ID
     */
    private Long sourceId;

    /**
     * 成绩状态
     *
     * 1 = 有效
     * 0 = 已删除 / 作废
     */
    private Short status;

    /**
     * 管理员隐藏状态
     *
     * 0 = 正常
     * 1 = 管理员隐藏
     */
    private Short adminHidden;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 该成绩属于当前学期的第几周
     *
     * 由学期开始日期动态推算，学期未配置开始日期时为 null。
     */
    private Integer week;
}
