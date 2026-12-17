import { post } from './request'
import { useAuthStore } from '@/stores/auth'

/** AI 生成人物生平小传（覆盖已有多传前由调用方确认） */
export const generateBiography = (personId: string) =>
  post<string>(`/v1/ai/persons/${personId}/biography`, undefined, { timeout: 120000 })

/** 问答历史消息 */
export interface ChatMsg {
  role: 'user' | 'assistant'
  content: string
}

/**
 * 家族问答助手（SSE 流式）。
 * 不用 axios：XHR 无法增量读取流式响应，且其超时会掐断长流；
 * fetch + ReadableStream 是浏览器 SSE 客户端标准做法，并支持 AbortController 停止生成。
 *
 * @param onDelta   逐段回调（增量文本）
 * @param onError   出错回调（服务端 error 事件 / 网络异常）
 * @param signal    传入 AbortController.signal 可停止生成
 */
export async function streamChat(
  familyId: string,
  messages: ChatMsg[],
  onDelta: (piece: string) => void,
  onError: (message: string) => void,
  signal?: AbortSignal
): Promise<void> {
  const authStore = useAuthStore()
  let resp: Response
  try {
    resp = await fetch(`/api/v1/ai/families/${familyId}/chat/stream`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${authStore.token}`,
      },
      body: JSON.stringify({ messages }),
      signal,
    })
  } catch (e) {
    if ((e as Error).name !== 'AbortError') {
      onError('网络异常，请稍后再试')
    }
    return
  }

  if (!resp.ok || !resp.body) {
    onError('AI 服务暂时不可用，请稍后再试')
    return
  }

  const reader = resp.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''

  const handleEvent = (raw: string) => {
    for (const line of raw.split('\n')) {
      if (!line.startsWith('data:')) continue
      const payload = line.slice(5).trim()
      if (!payload) continue
      if (payload === '[DONE]') return
      try {
        const obj = JSON.parse(payload) as { delta?: string; error?: string }
        if (obj.error) {
          onError(obj.error)
          return
        }
        if (obj.delta) onDelta(obj.delta)
      } catch {
        // 非 JSON 的 data 行忽略
      }
    }
  }

  try {
    for (;;) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      // SSE 事件以空行分隔
      const parts = buffer.split('\n\n')
      buffer = parts.pop() ?? ''
      for (const part of parts) handleEvent(part)
    }
    if (buffer.trim()) handleEvent(buffer)
  } catch (e) {
    if ((e as Error).name !== 'AbortError') {
      onError('连接中断，请重试')
    }
  }
}
