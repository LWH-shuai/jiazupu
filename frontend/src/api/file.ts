import request, { Result } from './request'

export interface FileUploadVO {
  storageKey: string
  accessUrl: string
}

/** 上传可选参数：进度回调与取消信号（大文件如 1GB 视频上传场景） */
export interface UploadOptions {
  /** 上传进度回调（0-100） */
  onProgress?: (percent: number) => void
  /** 取消信号，用于主动取消上传 */
  signal?: AbortSignal
}

/**
 * 上传文件（走后端中转，返回 storageKey）
 * @param category 文件类别（image/video/audio/pdf），由用户显式选择；不传则后端按扩展名推断
 * @param options 可选：进度回调 / 取消信号；上传请求不受全局超时限制
 */
export async function uploadFile(
  file: File,
  bizType: string,
  familyId: string,
  category?: string,
  options?: UploadOptions
): Promise<FileUploadVO> {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('bizType', bizType)
  formData.append('familyId', String(familyId))
  if (category) {
    formData.append('category', category)
  }
  const res = await request.post('/v1/files', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 0, // 大视频上传耗时远超全局超时，单独禁用超时兜底
    onUploadProgress: (e) => {
      if (options?.onProgress && e.total) {
        options.onProgress(Math.round((e.loaded / e.total) * 100))
      }
    },
    signal: options?.signal,
  })
  return res.data
}

/**
 * 上传头像
 * @param file - 要上传的文件
 * @returns 返回 Result（data 为图片 URL 字符串）
 */
export async function uploadAvatar(file: File): Promise<Result<string>> {
  const formData = new FormData()
  formData.append('file', file) // 字段名与后端约定一致
  // 响应拦截器已解包为 Result，这里做类型收窄
  const res = (await request.post('v1/auth/uploadAvatar', formData, {
    headers: {
      'Content-Type': 'multipart/form-data',
    },
  })) as unknown as Result<string>
  return res
}