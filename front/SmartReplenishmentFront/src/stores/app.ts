import { ref } from 'vue'
import { defineStore } from 'pinia'

const STORE_KEY = 'sr_store_id'

interface StoreOption {
  id: number
  name: string
}

/** 当前门店选项（F1 主数据接口就绪后可改为接口读取） */
export const STORE_OPTIONS: StoreOption[] = [
  { id: 1, name: '上海静安店' },
  { id: 2, name: '上海徐汇店' },
]

export const useAppStore = defineStore('app', () => {
  const savedId = Number(localStorage.getItem(STORE_KEY) || '1')
  const currentStoreId = ref<number>(Number.isFinite(savedId) && savedId > 0 ? savedId : 1)
  const currentStoreName = ref<string>(
    STORE_OPTIONS.find((s) => s.id === currentStoreId.value)?.name ?? '上海静安店',
  )

  function setStore(id: number, name?: string) {
    currentStoreId.value = id
    currentStoreName.value = name ?? STORE_OPTIONS.find((s) => s.id === id)?.name ?? currentStoreName.value
    localStorage.setItem(STORE_KEY, String(id))
  }

  return { currentStoreId, currentStoreName, setStore }
})
