import request from './request'

export interface DictType {
  id: number
  code: string
  name: string
  description: string
  status: string
}

export interface DictItem {
  id: number
  dictCode: string
  value: string
  label: string
  sort: number
}

export const dictApi = {
  // 字典类型
  getTypes: () => request.get<DictType[]>('/api/dict/types'),
  addType: (data: Partial<DictType>) => request.post('/api/dict/types', data),
  updateType: (id: number, data: Partial<DictType>) => request.put(`/api/dict/types/${id}`, data),
  deleteType: (id: number) => request.delete(`/api/dict/types/${id}`),
  
  // 字典项
  getItems: (typeCode: string) => request.get<DictItem[]>(`/api/dict/items/${typeCode}`),
  addItem: (data: Partial<DictItem>) => request.post('/api/dict/items', data),
  updateItem: (id: number, data: Partial<DictItem>) => request.put(`/api/dict/items/${id}`, data),
  deleteItem: (id: number) => request.delete(`/api/dict/items/${id}`)
}
