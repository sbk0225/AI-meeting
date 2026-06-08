import api from './api'

export const chatApi = {
  /** 获取会话列表 */
  getSessions(page = 1, size = 20) {
    return api.get('/chat/sessions', { params: { page, size } })
  },

  /** 创建会话 */
  createSession(title = '新会话', type = 'chat') {
    return api.post('/chat/sessions', { title, type })
  },

  /** 获取会话详情 */
  getSession(sessionId) {
    return api.get(`/chat/sessions/${sessionId}`)
  },

  /** 删除会话 */
  deleteSession(sessionId) {
    return api.delete(`/chat/sessions/${sessionId}`)
  },

  /** 清空所有会话 */
  deleteAllSessions() {
    return api.delete('/chat/sessions/clear')
  },

  /** 发送消息（SSE 流式）— 直接返回 Response 对象 */
  sendMessageStream(sessionId, content, model = 'deepseek-v4-flash') {
    const token = localStorage.getItem('token')
    return fetch(`/api/v1/chat/sessions/${sessionId}/messages`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': token ? `Bearer ${token}` : '',
      },
      body: JSON.stringify({ content, model }),
    })
  },
}