import request from '@/utils/request'

/*
 * =========================================================
 * 贫困生管理（仅指定辅导员可见）
 *
 * 权限以后端 /povertyCenter/permission 为准，
 * 前端只根据该结果控制菜单与页面显示。
 * =========================================================
 */

const XLSX_MIME =
  'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'

export function getPovertyCenterPermission() {
  return request.get('/povertyCenter/permission')
}

/* ---------------- 困难学生名单 ---------------- */

export function listPovertyStudents(params) {
  return request.get('/povertyCenter/students', { params })
}

export function downloadPovertyStudentsTemplate() {
  return request.get('/povertyCenter/students/template', {
    responseType: 'blob',
  })
}

export function importPovertyStudents(formData) {
  return request.post('/povertyCenter/students/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

/* 修改单个学生的困难级别：level = 1 困难，2 特殊困难 */
export function updatePovertyStudentLevel(studentId, level) {
  return request.put(`/povertyCenter/students/${studentId}/level`, null, {
    params: { level },
  })
}

/* 从困难学生名单中移除单个学生 */
export function removePovertyStudent(studentId) {
  return request.delete(`/povertyCenter/students/${studentId}`)
}

/* ---------------- 参加活动情况 ---------------- */

export function listPovertyActivities(params) {
  return request.get('/povertyCenter/activities', { params })
}

export function downloadPovertyActivitiesTemplate() {
  return request.get('/povertyCenter/activities/template', {
    responseType: 'blob',
  })
}

export function importPovertyActivities(formData) {
  return request.post('/povertyCenter/activities/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

/* 已导入的活动名称（用于活动筛选） */
export function listPovertyActivityNames() {
  return request.get('/povertyCenter/activities/names')
}

/* 追加活动：参与学生模板 */
export function downloadPovertyActivityAppendTemplate() {
  return request.get('/povertyCenter/activities/append/template', {
    responseType: 'blob',
  })
}

/* 追加活动：把学生表格追加到指定活动 */
export function appendPovertyActivity(formData) {
  return request.post('/povertyCenter/activities/append', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

/* 删除单条活动参与记录 */
export function deletePovertyActivity(id) {
  return request.delete(`/povertyCenter/activities/${id}`)
}

/* ---------------- 获奖情况 ---------------- */

export function listPovertyAwards(params) {
  return request.get('/povertyCenter/awards', { params })
}

/* ---------------- 成绩与排名 ---------------- */

export function listPovertyGrades(params) {
  return request.get('/povertyCenter/grades', { params })
}

export function listPovertyGradeSemesters() {
  return request.get('/povertyCenter/grades/semesters')
}

export function downloadPovertyGradesTemplate() {
  return request.get('/povertyCenter/grades/template', {
    responseType: 'blob',
  })
}

export function importPovertyGrades(formData) {
  return request.post('/povertyCenter/grades/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

/* 删除整个学期的成绩与排名（仅管理员） */
export function deletePovertyGradesBySemester(semester) {
  return request.delete('/povertyCenter/grades/semester', {
    params: { semester },
  })
}

export { XLSX_MIME }
