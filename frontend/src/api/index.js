import request from './request'

/* ---------------- 认证与账号 ---------------- */
export const login = (data) => request.post('/auth/login', data)
export const register = (data) => request.post('/auth/register', data)
export const logout = () => request.post('/auth/logout')
export const getProfile = () => request.get('/auth/profile')
export const updateProfile = (data) => request.put('/auth/profile', data)
export const changePassword = (data) => request.put('/auth/password', data)
export const getMenus = () => request.get('/auth/menus')

/* ---------------- 工单 ---------------- */
export const createRepair = (data) => request.post('/repair', data)
export const getOrders = (params) => request.get('/repair/list', { params })
export const getOrder = (id) => request.get(`/repair/${id}`)
export const assignOrder = (id, technicianId) => request.put(`/repair/${id}/assign`, { technicianId })
export const arriveOrder = (id, location) => request.put(`/repair/${id}/arrive`, { location })
export const finishOrder = (id, data) => request.post(`/repair/${id}/finish`, data)
export const payOrder = (id) => request.put(`/repair/${id}/pay`)
export const cancelOrder = (id, reason) => request.put(`/repair/${id}/cancel`, { reason })
export const revisitOrder = (id, data) => request.put(`/repair/${id}/revisit`, data)
export const reworkOrder = (id) => request.post(`/repair/${id}/rework`)

/* ---------------- 报价 ---------------- */
export const submitQuote = (data) => request.post('/quote', data)
export const confirmQuote = (id, pass) => request.put(`/quote/${id}/confirm`, { pass })
export const getQuoteByOrder = (orderId) => request.get(`/quote/order/${orderId}`)

/* ---------------- 备件 ---------------- */
export const getParts = (params) => request.get('/part/list', { params })
export const getAllParts = () => request.get('/part/all')
export const savePart = (data) => request.post('/part', data)
export const stockIn = (data) => request.post('/part/in', data)
export const stocktake = (data) => request.post('/part/stocktake', data)
export const usePart = (data) => request.post('/part/use', data)
export const getPartUsages = (params) => request.get('/part/usage', { params })
export const getStockLogs = (params) => request.get('/part/logs', { params })
export const getLowStock = () => request.get('/part/low-stock')

/* ---------------- 师傅 ---------------- */
export const getTechnicians = (params) => request.get('/technician/list', { params })
export const getCandidates = (applianceType) => request.get('/technician/candidates', { params: { applianceType } })
export const getMyTech = () => request.get('/technician/mine')
export const saveTechnician = (data) => request.post('/technician', data)
export const toggleDuty = (id) => request.put(`/technician/${id}/duty`)

/* ---------------- 看板 ---------------- */
export const getOverview = () => request.get('/stat/overview')
export const getDispatcherBoard = () => request.get('/dispatcher/board')
export const getTechnicianBoard = () => request.get('/technician/board')
export const getWarehouseBoard = () => request.get('/warehouse/board')
export const getCustomerHome = () => request.get('/customer/home')

/* ---------------- 平台管理 ---------------- */
export const getUsers = (params) => request.get('/admin/users', { params })
export const toggleUser = (id) => request.put(`/admin/users/${id}/status`)
export const resetPassword = (id) => request.put(`/admin/users/${id}/password`)
export const getRoles = () => request.get('/admin/roles')
export const saveRole = (data) => request.post('/admin/roles', data)
export const getMenuTree = () => request.get('/admin/menus')
export const getAllMenus = () => request.get('/admin/menus/all')
export const getRoleMenus = (id) => request.get(`/admin/roles/${id}/menus`)
export const assignMenus = (id, menuIds) => request.put(`/admin/roles/${id}/menus`, { menuIds })
export const saveMenu = (data) => request.post('/admin/menus', data)
export const deleteMenu = (id) => request.delete(`/admin/menus/${id}`)
export const getNotices = (params) => request.get('/admin/notices', { params })
export const saveNotice = (data) => request.post('/admin/notices', data)
export const changeNoticeStatus = (id, status) => request.put(`/admin/notices/${id}/status`, { status })
export const getLogs = (params) => request.get('/admin/logs', { params })

/* ---------------- 公共 ---------------- */
export const getNoticeList = (params) => request.get('/notice/list', { params })
export const getDict = (type) => request.get(`/dict/${type}`)
export const uploadFile = (formData) =>
  request.post('/file/upload', formData, { headers: { 'Content-Type': 'multipart/form-data' } })
