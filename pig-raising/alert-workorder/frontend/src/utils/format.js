export const levelNames = { 1: '一般', 2: '较重', 3: '严重', 4: '紧急' }

export const levelClass = (level) => `level-${level || 1}`

export const alarmStatusNames = { 0: '待处理', 1: '已转工单', 2: '已关闭', 3: '已忽略' }

export const alarmStatusType = (status) => {
  switch (status) {
    case 0:
      return 'warning'
    case 1:
      return 'primary'
    case 2:
      return 'success'
    case 3:
      return 'info'
    default:
      return 'info'
  }
}

export const orderStatusNames = { 0: '待分派', 1: '处理中', 2: '待验收', 3: '已关闭' }

export const orderStatusType = (status) => {
  switch (status) {
    case 0:
      return 'danger'
    case 1:
      return 'warning'
    case 2:
      return 'primary'
    case 3:
      return 'success'
    default:
      return 'info'
  }
}

export const channelNames = {
  SITE: '站内消息',
  SMS: '短信通知',
  EMAIL: '邮件通知',
  WEBHOOK: '企业微信机器人'
}

export const formatNumber = (value, digits = 1) => {
  if (value === null || value === undefined || value === '') return '-'
  const number = Number(value)
  if (Number.isNaN(number)) return value
  return number.toFixed(digits).replace(/\.0$/, '')
}

export const formatTime = (value, withSeconds = false) => {
  if (!value) return '-'
  const text = String(value).replace('T', ' ')
  return withSeconds ? text : text.slice(0, 16)
}
