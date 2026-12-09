import request from '@/utils/request'

// 查询常见问题列表（App 端公共内容；后端未加匿名注解前游客会 401，silent 避免弹"登录过期"，页面用本地兜底内容）
export function listFaq(query) {
  return request({
    url: '/system/faq/app/list',
    method: 'get',
    params: query,
    silent: true
  })
}

// 查询常见问题详细
export function getFaq(id) {
  return request({
    url: '/system/faq/' + id,
    method: 'get'
  })
}
