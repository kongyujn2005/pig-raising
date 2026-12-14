// 系统基础支撑 —— 演示数据
// 后端（8106）就绪后删除本文件，并把 api/system.js 中的调用改为 request.get('/...) 真实接口

// 菜单权限树：key 与 sys_role.menu_keys 中逗号分隔的权限标识一致
export const menuTree = [
  {
    key: 'user',
    label: '人员权限管理',
    children: [
      { key: 'user:list', label: '用户列表查询' },
      { key: 'user:add', label: '新增用户' },
      { key: 'user:edit', label: '编辑用户' },
      { key: 'user:status', label: '启用 / 停用用户' },
      { key: 'user:password', label: '重置用户密码' }
    ]
  },
  {
    key: 'role',
    label: '角色定义管理',
    children: [
      { key: 'role:list', label: '角色列表查询' },
      { key: 'role:add', label: '新增角色' },
      { key: 'role:edit', label: '编辑角色 / 授权菜单' },
      { key: 'role:status', label: '启用 / 停用角色' }
    ]
  },
  {
    key: 'log',
    label: '操作日志审计',
    children: [
      { key: 'log:list', label: '日志列表查询' },
      { key: 'log:detail', label: '查看日志详情' },
      { key: 'log:export', label: '导出日志' }
    ]
  },
  {
    key: 'config',
    label: '系统基础配置',
    children: [
      { key: 'config:view', label: '查看配置项' },
      { key: 'config:edit', label: '保存配置项' }
    ]
  },
  {
    key: 'backup',
    label: '系统备份与恢复',
    children: [
      { key: 'backup:list', label: '备份记录查询' },
      { key: 'backup:create', label: '立即备份' },
      { key: 'backup:restore', label: '恢复备份' },
      { key: 'backup:delete', label: '删除备份' }
    ]
  }
]

// 角色定义管理
export const roles = [
  {
    id: 1,
    roleCode: 'ADMIN',
    roleName: '超级管理员',
    description: '拥有全部菜单与数据权限，仅限场长与信息化负责人使用',
    menuKeys: 'user:list,user:add,user:edit,user:status,user:password,role:list,role:add,role:edit,role:status,log:list,log:detail,log:export,config:view,config:edit,backup:list,backup:create,backup:restore,backup:delete',
    status: 1,
    createdAt: '2026-11-01 09:00:00'
  },
  {
    id: 2,
    roleCode: 'FARM_MGR',
    roleName: '养殖场长',
    description: '管理本场人员、角色与系统配置，可执行备份与恢复',
    menuKeys: 'user:list,user:add,user:edit,user:status,user:password,role:list,log:list,log:detail,log:export,config:view,config:edit,backup:list,backup:create,backup:restore,backup:delete',
    status: 1,
    createdAt: '2026-11-01 09:10:00'
  },
  {
    id: 3,
    roleCode: 'OPERATOR',
    roleName: '值班操作员',
    description: '仅可查看人员与日志，允许查看配置并执行日常手动备份',
    menuKeys: 'user:list,role:list,log:list,log:detail,log:export,config:view,backup:list,backup:create,backup:restore',
    status: 1,
    createdAt: '2026-11-02 14:25:00'
  },
  {
    id: 4,
    roleCode: 'AUDITOR',
    roleName: '审计专员',
    description: '只读查看人员、角色与操作日志，支持日志导出留档',
    menuKeys: 'user:list,role:list,log:list,log:detail,log:export,config:view',
    status: 1,
    createdAt: '2026-11-05 10:40:00'
  },
  {
    id: 5,
    roleCode: 'VIEWER',
    roleName: '只读访客',
    description: '演示账号专用，仅浏览列表，不可做任何写操作',
    menuKeys: 'user:list,role:list,log:list,config:view',
    status: 0,
    createdAt: '2026-11-12 16:05:00'
  }
]

// 人员权限管理
export const users = [
  { id: 1, username: 'admin', realName: '王建军', phone: '13800138001', roleId: 1, status: 1, lastLoginTime: '2026-12-14 08:52:31', createdAt: '2026-11-01 09:00:00' },
  { id: 2, username: 'zhangwei', realName: '张伟', phone: '13812345678', roleId: 2, status: 1, lastLoginTime: '2026-12-14 09:02:11', createdAt: '2026-11-01 09:20:00' },
  { id: 3, username: 'liyan', realName: '李艳', phone: '13905516621', roleId: 3, status: 1, lastLoginTime: '2026-12-14 08:31:47', createdAt: '2026-11-02 14:30:00' },
  { id: 4, username: 'chenqiang', realName: '陈强', phone: '13600783382', roleId: 3, status: 1, lastLoginTime: '2026-12-13 18:31:02', createdAt: '2026-11-03 08:15:00' },
  { id: 5, username: 'zhaomin', realName: '赵敏', phone: '13711229876', roleId: 4, status: 1, lastLoginTime: '2026-12-13 17:20:39', createdAt: '2026-11-05 10:45:00' },
  { id: 6, username: 'sunhaoran', realName: '孙浩然', phone: '13500664412', roleId: 5, status: 0, lastLoginTime: '2026-12-03 17:41:05', createdAt: '2026-11-12 16:10:00' }
]

// 操作日志审计
export const logs = [
  { id: 8, createdAt: '2026-12-14 09:12:44', operator: '王建军', module: '人员权限管理', actionType: '新增', ip: '192.168.1.24', costMs: 68, result: '成功', detail: '新增用户 zhaomin（赵敏），所属角色 审计专员' },
  { id: 7, createdAt: '2026-12-14 09:02:13', operator: '张伟', module: '系统基础配置', actionType: '修改', ip: '192.168.1.31', costMs: 42, result: '成功', detail: '告警短信开关 alarm_sms_enabled：false -> true' },
  { id: 6, createdAt: '2026-12-14 08:55:31', operator: '李艳', module: '操作日志审计', actionType: '查询', ip: '192.168.1.42', costMs: 15, result: '成功', detail: '查询条件：2026-12-14 00:00:00 ~ 2026-12-14 08:55:00，操作类型 修改，命中 3 条' },
  { id: 5, createdAt: '2026-12-14 08:47:02', operator: '王建军', module: '角色定义管理', actionType: '修改', ip: '192.168.1.24', costMs: 51, result: '成功', detail: '为角色 OPERATOR（值班操作员）追加权限 backup:restore' },
  { id: 4, createdAt: '2026-12-13 22:10:58', operator: '系统', module: '系统备份与恢复', actionType: '备份', ip: '10.10.0.5', costMs: 3260, result: '成功', detail: '生成手动备份文件 system_base_20261213_221000.sql，大小 127.0 MB' },
  { id: 3, createdAt: '2026-12-13 18:31:07', operator: '陈强', module: '人员权限管理', actionType: '停用', ip: '192.168.1.51', costMs: 55, result: '成功', detail: '停用用户 sunhaoran（孙浩然），原因：离场轮换' },
  { id: 2, createdAt: '2026-12-13 17:20:45', operator: '赵敏', module: '操作日志审计', actionType: '导出', ip: '192.168.1.62', costMs: 128, result: '成功', detail: '导出 2026-12-13 操作日志 214 条，格式 CSV' },
  { id: 1, createdAt: '2026-12-13 09:03:22', operator: '李艳', module: '人员权限管理', actionType: '登录', ip: '192.168.1.42', costMs: 210, result: '失败', detail: '登录失败：账号 liyan 密码错误，当日累计失败 1 次' }
]

// 系统基础配置
export const configs = [
  { id: 1, configKey: 'platform_name', configName: '平台名称', configValue: '智慧养殖环境监控与预警系统', valueType: '文本', description: '显示在浏览器标题、基座顶栏与登录页', editable: 1, updatedBy: '王建军', updatedAt: '2026-12-10 10:00:00' },
  { id: 2, configKey: 'barn_limit', configName: '栏舍数量上限', configValue: '24', valueType: '数字', description: '超过上限后养殖业务子系统不允许新建栏舍', editable: 1, updatedBy: '王建军', updatedAt: '2026-12-10 10:00:00' },
  { id: 3, configKey: 'data_retention_days', configName: '数据保留天数', configValue: '180', valueType: '数字', description: '环境采集与操作日志的保留天数，超期由定时任务清理', editable: 1, updatedBy: '张伟', updatedAt: '2026-12-11 09:15:00' },
  { id: 4, configKey: 'alarm_sms_enabled', configName: '告警短信开关', configValue: 'true', valueType: '开关', description: '关闭后告警仅推送站内消息，不再发短信', editable: 1, updatedBy: '张伟', updatedAt: '2026-12-14 09:02:13' },
  { id: 5, configKey: 'system_theme', configName: '系统主题', configValue: '绿色', valueType: '枚举', description: '可选 绿色 / 蓝色 / 深色，保存后刷新页面生效', editable: 1, updatedBy: '王建军', updatedAt: '2026-12-08 15:40:00' },
  { id: 6, configKey: 'session_timeout_minutes', configName: '登录超时（分钟）', configValue: '30', valueType: '数字', description: '无操作超过该时长自动退出登录', editable: 1, updatedBy: '王建军', updatedAt: '2026-12-08 15:40:00' }
]

// 系统备份与恢复
export const backups = [
  { id: 4, fileName: 'system_base_20261214_020000.sql', fileSize: 134742016, backupType: '自动', status: '成功', operator: '系统', remark: '每日 02:00 定时全量备份', createdAt: '2026-12-14 02:00:00', restoredAt: null },
  { id: 3, fileName: 'system_base_20261213_221000.sql', fileSize: 133169152, backupType: '手动', status: '成功', operator: '王建军', remark: '升级前手工备份', createdAt: '2026-12-13 22:10:00', restoredAt: '2026-12-13 22:35:00' },
  { id: 2, fileName: 'system_base_20261213_020000.sql', fileSize: 132120576, backupType: '自动', status: '成功', operator: '系统', remark: '每日 02:00 定时全量备份', createdAt: '2026-12-13 02:00:00', restoredAt: null },
  { id: 1, fileName: 'system_base_20261212_020000.sql', fileSize: 130023424, backupType: '自动', status: '失败', operator: '系统', remark: '磁盘剩余空间不足 1GB，备份中断', createdAt: '2026-12-12 02:00:00', restoredAt: null }
]
