import { get } from './request'
import type { JoinRequestVO, PageResult } from './family'
import type { TimelineEventVO } from './timeline'
import type { MuseumItemVO } from './museum'

export const getMyJoinRequests = (pageNo = 1, pageSize = 20) =>
  get<PageResult<JoinRequestVO>>('/v1/me/join-requests', { pageNo, pageSize })

export const getMyTimelineSubmissions = (pageNo = 1, pageSize = 20) =>
  get<PageResult<TimelineEventVO>>('/v1/me/timeline-submissions', { pageNo, pageSize })

export const getMyMuseumSubmissions = (pageNo = 1, pageSize = 20) =>
  get<PageResult<MuseumItemVO>>('/v1/me/museum-submissions', { pageNo, pageSize })
