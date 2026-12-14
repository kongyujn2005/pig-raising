import * as XLSX from 'xlsx'

/**
 * 导出为 Excel（.xlsx）
 * @param {string} fileName 文件名（不含扩展名）
 * @param {string[]} headers 表头
 * @param {Array<Array<any>>} rows 数据行
 * @param {string} sheetName 工作表名
 */
export function exportExcel(fileName, headers, rows, sheetName = '数据') {
  const ws = XLSX.utils.aoa_to_sheet([headers, ...rows])
  ws['!cols'] = headers.map((h, i) => ({
    wch: Math.min(40, Math.max(12, String(h).length * 2 + 4, ...rows.slice(0, 200).map((r) => String(r[i] ?? '').length * 1.8 + 4)))
  }))
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, sheetName.slice(0, 30))
  XLSX.writeFile(wb, `${fileName}.xlsx`)
}
