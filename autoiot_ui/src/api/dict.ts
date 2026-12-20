import request, { type Result } from './request'

export interface DictItemVO {
  dictType: string
  dictCode: number
  dictName: string
  sort: number
}

export const fetchDictItems = (dictType: string) =>
  request.get('/system/dict/items', { params: { dictType } }) as Promise<Result<DictItemVO[]>>
