# Refresh Token Authentication Guide

## 🎯 概述

实现了 **Refresh Token** 机制，提升用户体验和安全性：

| Token 类型 | 有效期 | 用途 | 存储位置 |
|-----------|--------|------|---------|
| **Access Token** | 15 分钟 | 调用 API | 客户端内存/localStorage |
| **Refresh Token** | 7 天 | 获取新 Access Token | 数据库 + 客户端 |

---

## 📋 配置说明

### `application.yml`
```yaml
app:
  jwt:
    secret: ${JWT_SECRET}
    user-expiration-ms: 900000       # 15 分钟 (access token)
    admin-expiration-ms: 900000      # 15 分钟 (admin access token)
    refresh-expiration-ms: 604800000 # 7 天 (refresh token)
```

---

## 🔄 工作流程

### 1️⃣ 登录（Email OTP / Google）

**请求：**
```bash
POST /api/auth/email/login
Content-Type: application/json

{
  "email": "user@example.com",
  "code": "123456"
}
```

**响应：**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
    "tokenType": "Bearer",
    "userId": 123,
    "email": "user@example.com",
    "username": "user",
    "roles": ["ROLE_USER"],
    "authProvider": "LOCAL"
  }
}
```

**客户端应该：**
- ✅ 保存 `accessToken`（localStorage/sessionStorage）
- ✅ 保存 `refreshToken`（localStorage，或 HttpOnly cookie 更安全）
- ✅ 保存用户信息（userId, email, username, roles）

---

### 2️⃣ 调用 API（使用 Access Token）

**请求：**
```bash
GET /api/users/me
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**正常响应（15 分钟内）：**
```json
{
  "success": true,
  "data": { ... }
}
```

**Access Token 过期（15 分钟后）：**
```json
{
  "success": false,
  "message": "Token expired",
  "code": 401
}
```

---

### 3️⃣ 刷新 Access Token（无需重新登录）

当收到 `401` 错误且 refresh token 还有效时：

**请求：**
```bash
POST /api/auth/refresh
Content-Type: application/json

{
  "refreshToken": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
}
```

**响应：**
```json
{
  "success": true,
  "message": "Token refreshed successfully",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",  // 新的 access token
    "refreshToken": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",  // 同一个 refresh token
    "tokenType": "Bearer",
    "userId": 123,
    "email": "user@example.com",
    "username": "user",
    "roles": ["ROLE_USER"],
    "authProvider": "LOCAL"
  }
}
```

**客户端应该：**
- ✅ 更新 `accessToken` 为新的值
- ✅ 重新尝试之前失败的 API 请求

---

### 4️⃣ Refresh Token 也过期了（7 天后）

**响应：**
```json
{
  "success": false,
  "message": "Refresh token has expired",
  "code": 400
}
```

**客户端应该：**
- ❌ 清除本地 token
- 🔄 跳转到登录页面
- 📧 重新发送 OTP 或用 Google 登录

---

## 💻 前端实现示例（JavaScript/TypeScript）

### Axios Interceptor（自动刷新）

```javascript
import axios from 'axios';

const api = axios.create({
  baseURL: 'http://localhost:8081/api'
});

// 请求拦截器：添加 access token
api.interceptors.request.use(
  config => {
    const accessToken = localStorage.getItem('accessToken');
    if (accessToken) {
      config.headers.Authorization = `Bearer ${accessToken}`;
    }
    return config;
  },
  error => Promise.reject(error)
);

// 响应拦截器：自动刷新 token
api.interceptors.response.use(
  response => response,
  async error => {
    const originalRequest = error.config;

    // 如果是 401 且还没重试过
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;

      try {
        const refreshToken = localStorage.getItem('refreshToken');
        
        // 调用刷新接口
        const { data } = await axios.post('http://localhost:8081/api/auth/refresh', {
          refreshToken
        });

        // 更新 access token
        localStorage.setItem('accessToken', data.data.accessToken);

        // 重新发送原请求
        originalRequest.headers.Authorization = `Bearer ${data.data.accessToken}`;
        return api(originalRequest);
      } catch (refreshError) {
        // Refresh token 也失效了，跳转登录
        localStorage.clear();
        window.location.href = '/login';
        return Promise.reject(refreshError);
      }
    }

    return Promise.reject(error);
  }
);

export default api;
```

### React 示例

```javascript
// 登录
const login = async (email, code) => {
  const response = await axios.post('/api/auth/email/login', { email, code });
  const { accessToken, refreshToken, userId, username, roles } = response.data.data;
  
  localStorage.setItem('accessToken', accessToken);
  localStorage.setItem('refreshToken', refreshToken);
  localStorage.setItem('user', JSON.stringify({ userId, username, roles }));
};

// 退出
const logout = () => {
  localStorage.clear();
  window.location.href = '/login';
};
```

---

## 🗄️ 数据库结构

### `refresh_tokens` 表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT | 主键 |
| `token` | VARCHAR(255) | UUID 格式的 token（唯一） |
| `user_id` | BIGINT | 外键，关联 users 表 |
| `expires_at` | TIMESTAMP | 过期时间 |
| `created_at` | TIMESTAMP | 创建时间 |
| `revoked` | BOOLEAN | 是否已撤销（默认 false） |

**索引：**
- ✅ `idx_token` (token)
- ✅ `idx_user_id` (user_id)

---

## 🛡️ 安全特性

### ✅ 已实现
- **数据库持久化**：Refresh token 存储在数据库，可以追踪和撤销
- **过期检查**：验证时检查是否过期
- **撤销机制**：logout 时可以撤销 token
- **UUID 随机生成**：不可预测

### 🎯 未来优化建议
- [ ] **Token 轮转**：每次刷新时生成新的 refresh token
- [ ] **设备绑定**：记录 IP、User-Agent，检测异常登录
- [ ] **限流**：同一 refresh token 短时间内只能刷新一次
- [ ] **清理任务**：定期删除过期的 refresh token

---

## 🧪 测试流程

### 1. 登录并获取 tokens
```bash
curl -X POST http://localhost:8081/api/auth/email/login \
  -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","code":"123456"}'
```

### 2. 使用 access token 调用 API
```bash
curl http://localhost:8081/api/users/me \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

### 3. 等待 15 分钟后，使用 refresh token 刷新
```bash
curl -X POST http://localhost:8081/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"YOUR_REFRESH_TOKEN"}'
```

---

## 📊 时间对比

| 场景 | 之前（无 Refresh Token） | 现在（有 Refresh Token） |
|------|------------------------|------------------------|
| Access Token 有效期 | 30 分钟 | **15 分钟** ↓ |
| 安全性 | 中等（token 泄露风险高） | **高**（短期 token + 可撤销） |
| 用户重新登录频率 | 每 30 分钟 | **每 7 天** ✅ |
| 被盗 token 影响 | 30 分钟内可用 | **15 分钟内可用** ↓ |

---

## 🚀 总结

✅ **用户体验提升**：7 天内无需重新输入 OTP  
✅ **安全性增强**：Access token 缩短到 15 分钟  
✅ **可管理性**：数据库存储，可随时撤销  
✅ **标准实践**：符合 OAuth2 最佳实践  

---

**作者：** GitHub Copilot  
**日期：** 2026-05-27  
**版本：** v1.0

