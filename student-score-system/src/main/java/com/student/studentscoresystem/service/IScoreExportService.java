package com.student.studentscoresystem.service;

import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

public interface IScoreExportService {

    /**
     * 导出指定学期、指定班级的部门加减分汇总
     *
     * @param semesterId 学期ID
     * @param className 班级名称
     * @param response HTTP响应
     */
    void export(
            Long semesterId,
            String className,
            HttpServletResponse response
    );


    /**
     * 按范围导出指定学期的加减分汇总。
     *
     * 与 {@link #export} 使用完全相同的 Excel 生成逻辑，
     * 保证导出格式一致。
     *
     * @param semesterId   学期ID
     * @param scope        范围：GRADE（全年级）/ CLASS（各班）
     * @param grade        年级关键字，scope = GRADE 时使用，如「24级」
     * @param className    班级关键字，scope = CLASS 时使用
     * @param response     HTTP响应
     */
    void exportByScope(
            Long semesterId,
            String scope,
            String grade,
            String className,
            HttpServletResponse response
    );


    /**
     * 列出系统内已有的学年（如 2025-2026），按学年倒序。
     */
    List<String> listAcademicYears();


    /**
     * 导出指定学年、指定班级的学年加减分汇总。
     *
     * 自动把该学年所有学期（第一学期 + 第二学期）的成绩合计：
     * 加分最高 40 分，减分不设上限。
     *
     * @param academicYear 学年，如「2025-2026」
     * @param className    班级名称
     * @param response     HTTP 响应
     */
    void exportAcademicYear(
            String academicYear,
            String className,
            HttpServletResponse response
    );
}
