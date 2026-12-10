package com.student.studentscoresystem.utils;

import com.student.studentscoresystem.entity.SysSemester;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * =========================================================
 * 成绩「第 X 周」计算
 * =========================================================
 *
 * 规则与 Excel 导出保持一致：
 *
 * 1. 以当前学期开始日期为第 1 周第一天；
 * 2. 每满 7 天进入下一周；
 * 3. 早于学期开始的时间按第 1 周算；
 * 4. 学期配置了结束日期时不超出总周数；
 * 5. 学期开始日期为空或记录没有时间时返回 null。
 *
 * 周次由学期配置动态推算，不落库，
 * 因此学期起止日期一改，周次会跟着变。
 * =========================================================
 */
public final class ScoreWeekCalculator {

    private ScoreWeekCalculator() {
    }

    public static Integer resolveWeek(
            SysSemester semester,
            LocalDateTime time
    ) {

        if (semester == null
                || semester.getStartDate() == null
                || time == null) {

            return null;
        }

        LocalDate startDate = semester.getStartDate();

        LocalDate recordDate = time.toLocalDate();

        int week = (int) (
                ChronoUnit.DAYS.between(startDate, recordDate) / 7
        ) + 1;

        if (week < 1) {

            week = 1;
        }

        if (semester.getEndDate() != null) {

            long totalDays = ChronoUnit.DAYS.between(
                    startDate,
                    semester.getEndDate()
            );

            int totalWeeks = (int) (totalDays / 7) + 1;

            if (totalWeeks > 0 && week > totalWeeks) {

                week = totalWeeks;
            }
        }

        return week;
    }

    /**
     * 「第 N 周」文案，周次为空时返回空字符串
     */
    public static String weekLabel(Integer week) {

        return week == null ? "" : "第" + week + "周";
    }
}
