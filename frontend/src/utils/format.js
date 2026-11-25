/**
 * 全局时间 / 金额格式化 + 业务状态字典
 * 全系统统一调用，禁止在模板里手写 slice 或 toLocaleString
 */

function pad(n) {
  return n < 10 ? '0' + n : '' + n
}

/**
 * @param {string|number|Date} value 后端统一返回 yyyy-MM-dd HH:mm:ss
 * @param {string} pattern 支持 YYYY MM DD HH mm ss
 */
export function formatTime(value, pattern = 'YYYY-MM-DD HH:mm:ss') {
  if (!value) return '—'
  let d
  if (value instanceof Date) {
    d = value
  } else if (typeof value === 'number') {
    d = new Date(value)
  } else {
    // Safari 不接受 "2026-10-31 09:12:00"
    d = new Date(String(value).replace(/-/g, '/').replace('T', ' ').slice(0, 19))
  }
  if (isNaN(d.getTime())) return String(value)
  return pattern
    .replace('YYYY', d.getFullYear())
    .replace('MM', pad(d.getMonth() + 1))
    .replace('DD', pad(d.getDate()))
    .replace('HH', pad(d.getHours()))
    .replace('mm', pad(d.getMinutes()))
    .replace('ss', pad(d.getSeconds()))
}

export function formatDate(value) {
  return formatTime(value, 'YYYY-MM-DD')
}

export function formatMinute(value) {
  return formatTime(value, 'MM-DD HH:mm')
}

/** 金额：千分位 + 两位小数，全站统一 */
export function money(value) {
  if (value === null || value === undefined || value === '') return '—'
  const n = Number(value)
  if (isNaN(n)) return String(value)
  return n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

/** 金额简写：超过 1 万显示「万元」 */
export function moneyShort(value) {
  const n = Number(value || 0)
  if (n >= 10000) return (n / 10000).toFixed(1) + ' 万'
  return money(n)
}

/* ---------------- 状态字典（与后端 tinyint 取值一致） ---------------- */

/** 工单 0-6 */
export const ORDER_STATUS = {
  0: { text: '待派单', type: 'warning', color: '#d99a2b' },
  1: { text: '已派单', type: 'primary', color: '#27507c' },
  2: { text: '已上门', type: 'primary', color: '#27507c' },
  3: { text: '已报价', type: 'warning', color: '#d99a2b' },
  4: { text: '维修中', type: 'primary', color: '#e07b39' },
  5: { text: '已完成', type: 'success', color: '#2f8f6b' },
  6: { text: '已取消', type: 'danger', color: '#c05a4a' }
}

/** 优先级 1-3 */
export const PRIORITY = {
  1: { text: '普通', type: 'info' },
  2: { text: '加急', type: 'warning' },
  3: { text: '紧急', type: 'danger' }
}

/** 报价确认 0-2 */
export const QUOTE_STATUS = {
  0: { text: '待客户确认', type: 'warning' },
  1: { text: '客户已确认', type: 'success' },
  2: { text: '客户已拒绝', type: 'danger' }
}

/** 支付 0-1 */
export const PAY_STATUS = {
  0: { text: '未支付', type: 'warning' },
  1: { text: '已支付', type: 'success' }
}

/** 库存流水类型 1-3 */
export const STOCK_TYPE = {
  1: { text: '入库', type: 'success' },
  2: { text: '领用出库', type: 'warning' },
  3: { text: '盘点调整', type: 'info' }
}

export const APPLIANCES = ['空调', '冰箱', '洗衣机', '热水器', '油烟机', '燃气灶', '电路', '水路']
export const AREAS = ['城东', '城西', '高新', '江北', '老城', '滨湖']

export const ROLE_LABEL = {
  ADMIN: '平台管理员',
  DISPATCHER: '调度员',
  TECHNICIAN: '维修师傅',
  WAREHOUSE: '仓库',
  CUSTOMER: '客户'
}

export function dictText(dict, key) {
  return dict[key] ? dict[key].text : '—'
}

export function dictType(dict, key) {
  return dict[key] ? dict[key].type : 'info'
}

/** 工单状态对应的进度节点（5 个主节点） */
export function statusStep(status) {
  const map = { 0: 0, 1: 1, 2: 2, 3: 3, 4: 4, 5: 5, 6: 0 }
  return map[status] === undefined ? 0 : map[status]
}
