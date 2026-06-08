import api from './api'

export const resumeApi = {
  /** 上传简历文件 */
  upload(file) {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/resumes', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },

  /** 提交纯文本简历 */
  parseText(text) {
    return api.post('/resumes/parse', { text })
  },

  /** 获取简历列表 */
  list() {
    return api.get('/resumes')
  },

  /** 获取简历详情 */
  get(resumeId) {
    return api.get(`/resumes/${resumeId}`)
  },

  /** AI解析简历 */
  parse(resumeId) {
    return api.post(`/resumes/${resumeId}/parse`, {}, { timeout: 120000 })
  },

  /** 更新解析结果 */
  updateParsed(resumeId, data) {
    return api.put(`/resumes/${resumeId}/parsed`, data)
  },

  /** 删除简历 */
  delete(resumeId) {
    return api.delete(`/resumes/${resumeId}`)
  }
}

export const interviewApi = {
  /** 获取职位列表 */
  getPositions() {
    return api.get('/interview/positions')
  },

  /** 创建面试会话 */
  createSession(resumeId, positionCode) {
    return api.post('/interview/sessions', { resumeId, positionCode }, { timeout: 120000 })
  },

  /** 获取面试详情 */
  getSession(sessionId) {
    return api.get(`/interview/sessions/${sessionId}`)
  },

  /** 提交回答 */
  submitAnswer(sessionId, answer) {
    return api.post(`/interview/sessions/${sessionId}/answer`, { answer }, { timeout: 60000 })
  },

  /** 提交追问回答 */
  submitFollowUp(sessionId, answer) {
    return api.post(`/interview/sessions/${sessionId}/follow-up`, { answer }, { timeout: 60000 })
  },

  /** 获取面试报告 */
  getReport(sessionId) {
    return api.get(`/interview/sessions/${sessionId}/report`, { timeout: 120000 })
  },

  /** 获取面试历史 */
  listSessions(page = 1, size = 20) {
    return api.get('/interview/sessions', { params: { page, size } })
  },

  /** 删除面试记录 */
  deleteSession(sessionId) {
    return api.delete(`/interview/sessions/${sessionId}`)
  }
}
