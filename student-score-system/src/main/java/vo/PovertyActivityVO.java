package com.student.studentscoresystem.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 贫困生参加活动情况
 */
@Data
public class PovertyActivityVO {

    private Long id;

    private Long studentId;

    private String studentNo;

    private String realName;

    private String className;

    private String activityName;

    private LocalDate activityDate;

    private String remark;

    /**
     * 该学生当前的贫困等级文案（普通 / 困难 / 特殊困难）
     */
    private String povertyLevelText;
}
