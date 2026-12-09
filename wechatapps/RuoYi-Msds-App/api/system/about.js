import request from '@/utils/request'

// 查询关于我们列表（App 端公共内容；后端未加匿名注解前游客会 401，silent 避免弹"登录过期"，页面有静态兜底）
export function listAbout(query) {
  return request({
    url: '/system/about/app/list',
    method: 'get',
    params: query,
    silent: true
  })
}

// 查询关于我们详细
export function getAbout(id) {
  return request({
    url: '/system/about/' + id,
    method: 'get'
  })
}
