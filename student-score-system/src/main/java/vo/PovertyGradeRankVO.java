package com.student.studentscoresystem.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 贫困生成绩与排名
 *
 * 排名口径：
 *   班级排名 = 同一学期、同一班级内按成绩从高到低的名次；
 *   专业排名 = 同一学期、同一专业内按成绩从高到低的名次。
 * 排名基于「已导入的成绩」计算（同分并列）。
 */
@Data
public class PovertyGradeRankVO {

    private Long studentId;

    private String studentNo;

    private String realName;

    private String className;

    private String major;

    private String semester;

    private BigDecimal studyScore;

    private BigDecimal comprehensiveScore;

    private Integer classRankStudy;

    private Integer classSizeStudy;

    private Integer majorRankStudy;

    private Integer majorSizeStudy;

    private Integer classRankComprehensive;

    private Integer classSizeComprehensive;

    private Integer majorRankComprehensive;

    private Integer majorSizeComprehensive;

    private String povertyLevelText;
}
