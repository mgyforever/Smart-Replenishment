import http from '@/api/request'

/** 下载二进制文件（报表导出等，responseType: 'blob'） */
export async function downloadFile(
  url: string,
  params: Record<string, unknown>,
  filename: string,
): Promise<void> {
  const blob = await http.get<Blob>(url, { params, responseType: 'blob' })
  const href = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = href
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(href)
}
