package com.student.studentscoresystem.dto;

import lombok.Data;

@Data
public class DepartmentScoreApplyAddDTO {
    /**
     * 学期ID
     */
    private Long semesterId;
    /**
     * 申报部门
     */
    private Long departmentId;

    /**
     * 被加减分学生
     */
    private Long studentId;

    /**
     * 部门加减分模板
     */
    private Long templateId;

    /**
     * 证明材料地址
     */
    private String evidenceUrl;

    /**
     * 同一项目的发生次数
     *
     * 不传或为 null 时按 1 次处理，
     * 最终分 = 模板分值 × 次数。
     */
    private Integer times;
}