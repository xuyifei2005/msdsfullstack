import request from '@/utils/request'

// 查询公告列表（后台预加载，无权限时静默失败，不弹错误提示）
export function listNotice(query) {
  return request({
    url: '/system/notice/list',
    method: 'get',
    params: query,
    silent: true
  })
}

// 查询公告详细
export function getNotice(noticeId) {
  return request({
    url: '/system/notice/' + noticeId,
    method: 'get'
  })
}
