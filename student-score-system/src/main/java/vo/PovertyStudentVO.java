package com.student.studentscoresystem.vo;

import lombok.Data;

/**
 * 贫困生列表项
 */
@Data
public class PovertyStudentVO {

    private Long studentId;

    private String studentNo;

    private String realName;

    private String className;

    private String major;

    /**
     * 0 = 普通学生，1 = 困难，2 = 特殊困难
     */
    private Integer povertyLevel;

    private String povertyLevelText;
}
