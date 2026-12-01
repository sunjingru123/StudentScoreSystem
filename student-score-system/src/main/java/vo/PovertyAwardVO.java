package com.student.studentscoresystem.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 贫困生获奖情况（来源：个人证书申报 score_apply）
 */
@Data
public class PovertyAwardVO {

    private Long applyId;

    private Long studentId;

    private String studentNo;

    private String realName;

    private String className;

    private String povertyLevelText;

    private String awardName;

    private String awardLevel;

    private String awardGrade;

    private String awardTime;

    private String awardCategory;

    /**
     * 0 = 待审核，1 = 审核通过，2 = 审核驳回
     */
    private Integer status;

    private String statusText;

    private BigDecimal score;
}
