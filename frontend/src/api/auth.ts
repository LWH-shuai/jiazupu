import { get, post, put } from './request'

export interface UserInfo {
  id: string
  phone: string
  nickname: string
  avatarUrl: string | null
  gender: number
}

export interface LoginResult {
  token: string
  userId: string
  nickname: string
  phone: string
  avatarUrl: string | null
}

export interface RegisterReq {
  phone: string
  captchaId: string
  captchaCode: string
  password: string
  nickname: string
}

export interface CaptchaInfo {
  captchaId: string
  /** 验证码图片 data URI（data:image/png;base64,...） */
  image: string
}

export function getCaptcha() {
  return get<CaptchaInfo>('/v1/auth/captcha')
}

export interface UserUpdate {
  phone: string
  nickname: string
  avatarUrl: string | null
  gender: number
}

export function register(data: RegisterReq) {
  return post<LoginResult>('/v1/auth/register', data)
}

export function login(data: { phone: string; password: string }) {
  return post<LoginResult>('/v1/auth/login', data)
}

export function logout() {
  return post<void>('/v1/auth/logout')
}

export function getMe() {
  return get<UserInfo>('/v1/auth/me')
}

export function updatePerson(data: UserInfo) {
  return post<void>('/v1/auth/update', data)
}

/** 修改密码（成功后需重新登录） */
export function changePassword(data: { oldPassword: string; newPassword: string }) {
  return post<void>('/v1/auth/change-password', data)
}

/** 注销账号（密码确认；需先转让管理员或解散家族；成功后立即退出登录） */
export function cancelAccount(data: { password: string }) {
  return post<void>('/v1/auth/cancel-account', data)
}

