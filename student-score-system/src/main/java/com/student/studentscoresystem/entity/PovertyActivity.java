package com.student.studentscoresystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 贫困生参加活动情况
 *
 * 由指定辅导员（邹老师）导入，仅用于贫困生管理的展示与统计，
 * 不参与任何加分审核流程。
 */
@Getter
@Setter
@TableName("poverty_activity")
public class PovertyActivity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private String studentNo;

    private String realName;

    private String className;

    private String activityName;

    private LocalDate activityDate;

    private String remark;

    private Long importerId;

    private LocalDateTime createTime;
}
