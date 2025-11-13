import axios from 'axios'
import { ElMessage } from 'element-plus'

// 创建axios实例
const request = axios.create({
  // baseURL: 'http://192.168.120.101', 
  baseURL: 'http://114.215.203.18',
  // baseURL: 'http://localhost:8080',
  // baseURL: '/api',
  timeout: 100000, // 增加超时时间（毫秒）
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求拦截器
request.interceptors.request.use(
  config => {
    console.log('发送请求:', config.url)
    return config
  },
  error => {
    console.error('请求错误:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
request.interceptors.response.use(
   response => {
    // 👇 如果是下载文件（blob），直接返回 response，不做任何处理
    if (response.config.responseType === 'blob') {
      return response; // 保留完整响应对象
    }

    // 否则按常规 JSON API 处理
    const res = response.data;
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败');
      return Promise.reject(new Error(res.message || '请求失败'));
    }
    return res;
  },
  error => {
    console.error('响应错误:', error);
    // 更友好的错误提示
    if (error.response) {
      const { data, status } = error.response;
      ElMessage.error(data?.message || `请求失败 (${status})`);
    } else if (error.request) {
      ElMessage.error('网络连接失败，请检查后端服务是否启动');
    } else {
      ElMessage.error('请求配置错误：' + error.message);
    }
    return Promise.reject(error);
  }
)

export default request