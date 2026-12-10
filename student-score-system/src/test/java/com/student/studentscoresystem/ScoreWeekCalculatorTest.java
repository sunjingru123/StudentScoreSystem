package com.student.studentscoresystem;

import com.student.studentscoresystem.entity.SysSemester;
import com.student.studentscoresystem.utils.ScoreWeekCalculator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 成绩「第 X 周」计算测试。
 *
 * 与 Excel 导出使用同一套规则：
 * 学期开始日为第 1 周第一天，每 7 天一递进，
 * 早于开学按第 1 周，超出学期结束按总周数封顶。
 */
class ScoreWeekCalculatorTest {

    private SysSemester semester() {

        SysSemester semester = new SysSemester();

        semester.setStartDate(LocalDate.of(2026, 9, 1));
        semester.setEndDate(LocalDate.of(2027, 1, 15));

        return semester;
    }

    @Test
    void firstDayIsWeekOne() {

        assertEquals(
                1,
                ScoreWeekCalculator.resolveWeek(
                        semester(),
                        LocalDateTime.of(2026, 9, 1, 10, 0)
                )
        );
    }

    @Test
    void everySevenDaysIsNextWeek() {

        assertEquals(
                2,
                ScoreWeekCalculator.resolveWeek(
                        semester(),
                        LocalDateTime.of(2026, 9, 8, 9, 0)
                )
        );

        assertEquals(
                3,
                ScoreWeekCalculator.resolveWeek(
                        semester(),
                        LocalDateTime.of(2026, 9, 15, 9, 0)
                )
        );
    }

    @Test
    void beforeSemesterStartCountsAsWeekOne() {

        assertEquals(
                1,
                ScoreWeekCalculator.resolveWeek(
                        semester(),
                        LocalDateTime.of(2026, 8, 20, 9, 0)
                )
        );
    }

    @Test
    void afterSemesterEndIsCappedAtTotalWeeks() {

        assertEquals(
                20,
                ScoreWeekCalculator.resolveWeek(
                        semester(),
                        LocalDateTime.of(2027, 3, 1, 9, 0)
                )
        );
    }

    @Test
    void missingSemesterOrTimeReturnsNull() {

        assertNull(
                ScoreWeekCalculator.resolveWeek(
                        null,
                        LocalDateTime.of(2026, 9, 1, 9, 0)
                )
        );

        assertNull(
                ScoreWeekCalculator.resolveWeek(
                        semester(),
                        null
                )
        );
    }
}
