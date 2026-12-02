package com.student.studentscoresystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 贫困生成绩（学习成绩 / 综测成绩）
 *
 * 用于计算班级排名与专业排名。
 * 同一学号 + 同一学期唯一，重复导入视为覆盖更新。
 */
@Getter
@Setter
@TableName("poverty_grade")
public class PovertyGrade implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private String studentNo;

    private String realName;

    private String className;

    private String major;

    private String semester;

    private BigDecimal studyScore;

    private BigDecimal comprehensiveScore;

    /**
     * 导入时自带的排名（可选，可空）
     *
     * 为空时由系统按已导入成绩自动计算。
     */
    private Integer classRankStudy;

    private Integer classSizeStudy;

    private Integer majorRankStudy;

    private Integer majorSizeStudy;

    private Integer classRankComprehensive;

    private Integer classSizeComprehensive;

    private Integer majorRankComprehensive;

    private Integer majorSizeComprehensive;

    private Long importerId;

    private LocalDateTime createTime;
}
