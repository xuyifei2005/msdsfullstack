import request from '@/utils/request'

// 移动端标签预览（公开只读，匿名可访问）
export function getLabelPublicPreview(msdsId, templateId) {
  return request({
    url: '/system/msds/label/public/preview/' + msdsId,
    method: 'get',
    params: templateId ? { templateId } : {}
  })
}

// 标签候选化学品检索（复用公共检索接口，游客受配额限制）
export function searchPublicMsds(query) {
  return request({
    url: '/system/msds/public/list',
    method: 'get',
    params: query
  })
}
