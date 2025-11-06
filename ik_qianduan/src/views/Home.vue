<template>
  <div class="home-page">
    <!-- 花瓣飘落效果 -->
    <div class="petal-container">
      <div class="petal" v-for="i in 50" :key="i"></div>
    </div>
    
    <!-- 顶部导航栏 -->
    <div class="navbar">
      <div class="logo">
        <img src="../assets/logo.png" alt="logo" class="logo-img" />
        <span class="title">IK智能练习室</span>
      </div>
      <div class="nav-actions">
        <el-button type="primary" @click="goToExam" icon="Document">考试入口</el-button>
        <el-button @click="goToRanking" icon="Trophy">考试排行榜</el-button>
        <el-button v-if="!userInfo" @click="showLoginDialog" icon="User">
          登录/注册
        </el-button>
        <el-dropdown v-else @command="handleUserCommand">
          <el-button>
            {{ userInfo.username }}<el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="admin" v-if="userInfo.role === 'admin'">后台管理</el-dropdown-item>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>

    <!-- 主体内容区域 -->
    <div class="main-container">
      <!-- 登录对话框 -->
      <el-dialog v-model="loginDialogVisible" title="用户登录" width="400px" :close-on-click-modal="false">
        <el-form :model="loginForm" :rules="loginRules" ref="loginFormRef" label-width="80px">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="loginForm.username" placeholder="请输入用户名" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" show-password />
          </el-form-item>
        </el-form>
        <template #footer>
          <div class="dialog-footer">
            <el-button @click="showRegisterDialog">没有账号？去注册</el-button>
            <el-button type="primary" @click="handleLogin" :loading="loginLoading">登录</el-button>
            <el-button @click="loginDialogVisible = false">取消</el-button>
          </div>
        </template>
      </el-dialog>

      <!-- 注册对话框 -->
      <el-dialog v-model="registerDialogVisible" title="用户注册" width="400px" :close-on-click-modal="false">
        <el-form :model="registerForm" :rules="registerRules" ref="registerFormRef" label-width="80px">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="registerForm.username" placeholder="请输入用户名" />
          </el-form-item>
          <el-form-item label="真实姓名" prop="realName">
            <el-input v-model="registerForm.realName" placeholder="请输入真实姓名" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="registerForm.password" type="password" placeholder="请输入密码（至少6位）" show-password />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input v-model="registerForm.confirmPassword" type="password" placeholder="请再次输入密码" show-password />
          </el-form-item>
          <el-form-item label="角色" prop="role">
            <el-select v-model="registerForm.role" placeholder="请选择角色">
              <el-option label="学生" value="student" />
              <el-option label="教师" value="teacher" />
            </el-select>
          </el-form-item>
        </el-form>
        <template #footer>
          <div class="dialog-footer">
            <el-button @click="showLoginDialog">已有账号？去登录</el-button>
            <el-button type="primary" @click="handleRegister" :loading="registerLoading">注册</el-button>
            <el-button @click="registerDialogVisible = false">取消</el-button>
          </div>
        </template>
      </el-dialog>
      
      <!-- 顶部横幅区域 -->
      <div class="hero-section">
        <!-- 轮播图区域 -->
        <div class="carousel-section">
          <el-carousel v-model="activeBannerIndex" :interval="5000" height="280px" indicator-position="inside"
            arrow="hover">
            <el-carousel-item v-for="(banner, index) in bannerList" :key="index">
              <div class="banner-item" @click="handleBannerClick(banner)">
                <img :src="banner.imageUrl" alt="" class="banner-img" />
              </div>
            </el-carousel-item>
          </el-carousel>
        </div>

        <!-- 轮播公告区域 -->
        <div class="notice-section">
          <div class="notice-header">
            <el-icon class="notice-icon">
              <Bell />
            </el-icon>
            <span class="notice-title">系统公告</span>
          </div>
          <div class="notice-carousel">
            <el-carousel direction="vertical" :interval="3000" height="220px" :show-arrow="false"
              indicator-position="none">
              <el-carousel-item v-for="(notice, index) in noticeList" :key="index">
                <div class="notice-item" @click="handleNoticeClick(notice)">
                  <div class="notice-date">
                    <span class="date-day">{{ formatNoticeDate(notice.createTime).day }}</span>
                    <span class="date-month">{{ formatNoticeDate(notice.createTime).month }}</span>
                  </div>
                  <div class="notice-content">
                    <h4 class="notice-item-title">{{ notice.title }}</h4>
                    <p class="notice-item-desc">{{ notice.content }}</p>
                    <div class="notice-meta">
                      <el-tag size="small" :type="getNoticeTypeTag(notice.type)">
                        {{ getNoticeTypeText(notice.type) }}
                      </el-tag>
                      <span class="notice-time">{{ formatTime(notice.createTime) }}</span>
                    </div>
                  </div>
                </div>
              </el-carousel-item>
            </el-carousel>
          </div>
        </div>
      </div>

      <!-- 快捷功能区域 -->
      <div class="quick-actions">
        <h2 class="section-title">快捷功能</h2>
        <div class="action-cards">
          <div class="action-card" @click="goToExam">
            <el-icon class="card-icon exam-icon">
              <Document />
            </el-icon>
            <h3>智能考试</h3>
            <p>AI智能出题，自动批阅，精准评估学习效果</p>
          </div>
          <div class="action-card" @click="goToPractice">
            <el-icon class="card-icon practice-icon">
              <Edit />
            </el-icon>
            <h3>智能刷题</h3>
            <p>AI推荐题目，个性化练习，智能分析弱项</p>
          </div>
          <div class="action-card" @click="goToRanking">
            <el-icon class="card-icon ranking-icon">
              <Trophy />
            </el-icon>
            <h3>学习排行</h3>
            <p>查看学习排名，与同学竞争，激发学习动力</p>
          </div>
         <div class="action-card" @click="goToAiSearch">
            <el-icon class="card-icon analysis-icon">
              <DataAnalysis />
            </el-icon>
            <h3>AI拍题</h3>
            <p>拍照识别题目，AI智能解题，详细步骤解析</p>
          </div>
          <div class="action-card" @click="goToVideos">
            <el-icon class="card-icon video-icon">
              <VideoPlay />
            </el-icon>
            <h3>视频百科</h3>
            <p>技术点讲解视频，分类学习，互动点赞分享</p>
          </div>
        </div>
      </div>

      <!-- 热门题目推荐 -->
      <div class="popular-section">
        <div class="section-header">
          <h2 class="section-title">热门题目</h2>
          <el-button text @click="goToPractice">查看更多 →</el-button>
        </div>
        <div class="popular-grid">
          <div class="popular-card" v-for="question in popularQuestions" :key="question.id">
            <div class="question-type">
              <el-tag :type="getQuestionTypeTag(question.type)" size="small">
                {{ getQuestionTypeText(question.type) }}
              </el-tag>
              <el-tag :type="getDifficultyType(question.difficulty)" size="small">
                {{ getDifficultyText(question.difficulty) }}
              </el-tag>
            </div>
            <h4 class="question-title">{{ question.title }}</h4>
            <p class="question-category">{{ question.categoryName }}</p>
            <div class="question-stats">
              <span class="view-count"><el-icon><View /></el-icon> {{ question.viewCount || 0 }}次查看</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 统计数据展示 -->
      <div class="stats-section">
        <div class="stats-grid">
          <div class="stat-card">
            <el-icon class="stat-icon">
              <Document />
            </el-icon>
            <div class="stat-content">
              <h3 class="stat-number">{{ stats.questionCount || 0 }}</h3>
              <p class="stat-label">题目总数</p>
            </div>
          </div>
          <div class="stat-card">
            <el-icon class="stat-icon">
              <User />
            </el-icon>
            <div class="stat-content">
              <h3 class="stat-number">{{ stats.userCount || 0 }}</h3>
              <p class="stat-label">用户总数</p>
            </div>
          </div>
          <div class="stat-card">
            <el-icon class="stat-icon">
              <Files />
            </el-icon>
            <div class="stat-content">
              <h3 class="stat-number">{{ stats.examCount || 0 }}</h3>
              <p class="stat-label">考试场次</p>
            </div>
          </div>
          <div class="stat-card">
            <el-icon class="stat-icon">
              <TrendCharts />
            </el-icon>
            <div class="stat-content">
              <h3 class="stat-number">{{ stats.todayExamCount || 0 }}</h3>
              <p class="stat-label">今日考试</p>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 管理员登录对话框 -->
    <el-dialog v-model="adminLoginVisible" title="管理员登录" width="400px" :close-on-click-modal="false">
      <el-form :model="adminLoginForm" :rules="adminLoginRules" ref="adminLoginFormRef" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="adminLoginForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="adminLoginForm.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adminLoginVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAdminLogin" :loading="adminLoginLoading">登录</el-button>
      </template>
    </el-dialog>

    <!-- 公告详情对话框 -->
    <el-dialog v-model="noticeDetailVisible" :title="selectedNotice?.title" width="600px">
      <div class="notice-detail" v-if="selectedNotice">
        <div class="notice-detail-meta">
          <el-tag :type="getNoticeTypeTag(selectedNotice.type)">
            {{ getNoticeTypeText(selectedNotice.type) }}
          </el-tag>
          <span class="notice-detail-time">{{ formatTime(selectedNotice.createTime) }}</span>
        </div>
        <div class="notice-detail-content" v-html="selectedNotice.content"></div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search, Document, Edit, Trophy, Bell, DataAnalysis, View, Check, User, Files, TrendCharts, VideoPlay, ArrowDown
} from '@element-plus/icons-vue'
import request from '../utils/request'

const router = useRouter()

// 用户信息
const userInfo = ref(null)
// 轮播图数据
const bannerList = ref([])

// 公告数据
const noticeList = ref([])

// 热门题目数据
const popularQuestions = ref([])

// 统计数据
const stats = ref({
  questionCount: 0,
  userCount: 0,
  examCount: 0,
  todayExamCount: 0
})

// 登录相关
const loginDialogVisible = ref(false)
const loginLoading = ref(false)
const loginFormRef = ref()
const loginForm = reactive({
  username: '',
  password: ''
})

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

// 注册相关
const registerDialogVisible = ref(false)
const registerLoading = ref(false)
const registerFormRef = ref()
const registerForm = reactive({
  username: '',
  realName: '',
  password: '',
  confirmPassword: '',
  role: ''
})

const registerRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== registerForm.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

// 检查本地存储中的用户信息
const checkUserInfo = () => {
  const storedUserInfo = localStorage.getItem('userInfo')
  if (storedUserInfo) {
    userInfo.value = JSON.parse(storedUserInfo)
  }
}

// 显示登录对话框
const showLoginDialog = () => {
  loginDialogVisible.value = true
}

// 处理登录
const handleLogin = async () => {
  if (!loginFormRef.value) return
  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loginLoading.value = true
      try {
        const res = await request.post('/api/user/login', {
          username: loginForm.username,
          password: loginForm.password
        })

        if (res.code === 200) {
          localStorage.setItem('userInfo', JSON.stringify(res.data))
          userInfo.value = res.data
          ElMessage.success('登录成功')
          loginDialogVisible.value = false
          loginForm.username = ''
          loginForm.password = ''
        } else {
          ElMessage.error(res.message || '登录失败')
        }
      } catch (error) {
        if (error.response?.data?.message) {
          const msg = error.response.data.message
          if (msg.includes('账号已被封禁')) {
            ElMessage.error('账号已被封禁，请联系管理员')
          } else {
            ElMessage.error(msg)
          }
        } else {
          ElMessage.error('登录失败，账号密码可能存在错误，请重试！')
        }
      } finally {
        loginLoading.value = false
      }
    }
  })
}

// 显示注册对话框
const showRegisterDialog = () => {
  loginDialogVisible.value = false
  registerDialogVisible.value = true
}

// 处理注册
const handleRegister = async () => {
  if (!registerFormRef.value) return
  await registerFormRef.value.validate(async (valid) => {
    if (valid) {
      registerLoading.value = true
      try {
        const res = await request.post('/api/user/register', {
          username: registerForm.username,
          realName: registerForm.realName,  
          password: registerForm.password,
          role: registerForm.role
        })

        if (res.code === 200) {
          ElMessage.success('注册成功，请登录')
          registerDialogVisible.value = false
          registerForm.username = ''
          registerForm.realName = ''
          registerForm.password = ''
          registerForm.confirmPassword = ''
          registerForm.role = ''
          loginDialogVisible.value = true
        } else {
          ElMessage.error(res.message || '注册失败')
        }
      } catch (e) {
        ElMessage.error('注册失败：' + (e.response?.data?.message || e.message))
      } finally {
        registerLoading.value = false
      }
    }
  })
}

// 用户下拉菜单处理
const handleUserCommand = (command) => {
  switch (command) {
    case 'admin':
      router.push('/admin')
      break
    case 'logout':
      handleLogout()
      break
  }
}

// 退出登录
const handleLogout = () => {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    localStorage.removeItem('userInfo')
    userInfo.value = null
    ElMessage.success('已退出登录')
  }).catch(() => {})
}

// 管理员登录相关
const adminLoginVisible = ref(false)
const adminLoginLoading = ref(false)
const adminLoginFormRef = ref()
const adminLoginForm = reactive({ username: '', password: '' })
const adminLoginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

// 公告详情
const noticeDetailVisible = ref(false)
const selectedNotice = ref(null)

// 轮播图当前索引
const activeBannerIndex = ref(0)

// 获取轮播图数据
const getBannerList = async () => {
  try {
    const res = await request.get('/api/banners/active')
    bannerList.value = res.data || []
  } catch (error) {
    bannerList.value = [
      {
        id: 1,
        title: '智能AI生成题目',
        description: '利用先进AI技术，快速生成高质量考试题目',
        imageUrl: '/api/banners/ai-generate.jpg',
        linkUrl: '/ai-generate',
        isActive: true
      },
      {
        id: 2,
        title: '海量题库资源',
        description: '覆盖多个学科领域，题目类型丰富多样',
        imageUrl: '/api/banners/question-bank.jpg',
        linkUrl: '/practice',
        isActive: true
      },
      {
        id: 3,
        title: '智能学习分析',
        description: '详细的答题报告，帮助您精准提升',
        imageUrl: '/api/banners/analysis.jpg',
        linkUrl: '/analysis',
        isActive: true
      }
    ]
  }
}

// 获取公告数据
const getNoticeList = async () => {
  try {
    const res = await request.get('/api/notices/latest', { params: { limit: 5 } })
    noticeList.value = res.data || []
  } catch (error) {
    noticeList.value = [
      {
        id: 1,
        title: '系统升级公告',
        content: '为了提供更好的服务体验，系统将于本周末进行升级维护。维护期间可能会出现短暂的服务中断，请大家合理安排考试时间。感谢您的理解与配合！',
        type: 'SYSTEM',
        createTime: '2024-06-24 10:00:00',
        isActive: true
      },
      {
        id: 2,
        title: '新增AI智能生成功能',
        content: '我们很高兴地宣布，系统新增了AI智能生成题目功能，可以快速生成高质量的考试题目。该功能支持多种题型和难度级别，让出题更加高效便捷。',
        type: 'FEATURE',
        createTime: '2024-06-23 15:30:00',
        isActive: true
      },
      {
        id: 3,
        title: '考试注意事项',
        content: '各位同学在参加在线考试时，请确保网络连接稳定，不要随意切换窗口。考试过程中如遇到技术问题，请及时联系技术支持。祝大家取得好成绩！',
        type: 'NOTICE',
        createTime: '2024-06-22 09:00:00',
        isActive: true
      }
    ]
  }
}

// 获取热门题目
const getPopularQuestions = async () => {
  try {
    const res = await request.get('/api/questions/popular', { params: { size: 6 } })
    popularQuestions.value = res.data || []
  } catch (error) {
    console.error('获取热门题目失败：', error)
  }
}

// 获取统计数据
const getStats = async () => {
  try {
    const res = await request.get('/api/stats/overview')
    if (res.code === 200) {
      stats.value = {
        questionCount: res.data.questionCount || 0,
        userCount: res.data.userCount || 0,
        examCount: res.data.examCount || 0,
        todayExamCount: res.data.todayExamCount || 0
      }
    } else {
      stats.value = {
        questionCount: 0,
        userCount: 0,
        examCount: 0,
        todayExamCount: 0
      }
    }
  } catch (error) {
    stats.value = {
      questionCount: 0,
      userCount: 0,
      examCount: 0,
      todayExamCount: 0
    }
  }
}

// 轮播图点击处理
const handleBannerClick = (banner) => {
  if (banner.linkUrl) {
    if (banner.linkUrl.startsWith('http://') || banner.linkUrl.startsWith('https://')) {
      window.open(banner.linkUrl, '_blank')
    } else {
      router.push(banner.linkUrl)
    }
  }
}

// 公告点击处理
const handleNoticeClick = (notice) => {
  selectedNotice.value = notice
  noticeDetailVisible.value = true
}

// 格式化公告日期
const formatNoticeDate = (dateStr) => {
  const date = new Date(dateStr)
  return {
    day: date.getDate().toString().padStart(2, '0'),
    month: (date.getMonth() + 1).toString().padStart(2, '0') + '月'
  }
}

// 格式化时间
const formatTime = (dateStr) => {
  return new Date(dateStr).toLocaleString('zh-CN')
}

// 获取公告类型标签样式
const getNoticeTypeTag = (type) => {
  const tagMap = {
    'SYSTEM': 'danger',
    'FEATURE': 'success',
    'NOTICE': 'warning'
  }
  return tagMap[type] || 'info'
}

// 获取公告类型文本
const getNoticeTypeText = (type) => {
  const textMap = {
    'SYSTEM': '系统',
    'FEATURE': '新功能',
    'NOTICE': '通知'
  }
  return textMap[type] || '其他'
}

// 获取题目类型标签样式
const getQuestionTypeTag = (type) => {
  const tagMap = {
    'CHOICE': 'primary',
    'JUDGE': 'success',
    'TEXT': 'warning'
  }
  return tagMap[type] || 'info'
}

// 获取题目类型文本
const getQuestionTypeText = (type) => {
  const textMap = {
    'CHOICE': '选择题',
    'JUDGE': '判断题',
    'TEXT': '简答题'
  }
  return textMap[type] || type
}

// 获取难度标签样式
const getDifficultyType = (difficulty) => {
  const typeMap = {
    'EASY': 'success',
    'MEDIUM': 'warning',
    'HARD': 'danger'
  }
  return typeMap[difficulty] || 'info'
}

// 获取难度文本
const getDifficultyText = (difficulty) => {
  const textMap = {
    'EASY': '简单',
    'MEDIUM': '中等',
    'HARD': '困难'
  }
  return textMap[difficulty] || difficulty
}

// 导航功能
const goToExam = () => {
  router.push('/exam/list')
}

const goToPractice = () => {
  router.push('/practice')
}

const goToRanking = () => {
  router.push('/exam-ranking')
}

const goToAiSearch = () => {
  router.push('/ai-search-question')
}

const goToVideos = () => {
  router.push('/videos')
}

// 管理员登录弹窗
const showAdminLogin = () => {
  adminLoginVisible.value = true
}

// 管理员登录
const handleAdminLogin = async () => {
  if (!adminLoginFormRef.value) return
  await adminLoginFormRef.value.validate(async (valid) => {
    if (valid) {
      adminLoginLoading.value = true
      try {
        const res = await request.post('/api/user/login', adminLoginForm)
        localStorage.setItem('userInfo', JSON.stringify(res.data))
        ElMessage.success('登录成功，正在跳转到管理员后台...')
        adminLoginVisible.value = false
        adminLoginForm.username = ''
        adminLoginForm.password = ''
        router.push('/admin')
      } catch (e) {
      } finally {
        adminLoginLoading.value = false
      }
    }
  })
}

// 初始化
onMounted(() => {
  checkUserInfo()
  getBannerList()
  getNoticeList()
  getPopularQuestions()
  getStats()
})

// 组件卸载前清理
onBeforeUnmount(() => {})
</script>

<style scoped>
/* 整体风格调整为樱花粉主题 */
.home-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #fadadd 0%, #f5c6d6 100%);
  color: #333;
  position: relative;
  overflow-x: hidden;
}

/* 添加花瓣飘落动画效果 */
.petal-container {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 0;
}

.petal {
  position: absolute;
  top: -20px;
  background: linear-gradient(135deg, #f8a5c2, #f78fb3);
  border-radius: 50% 50% 20% 80%;
  opacity: 0.7;
  animation: falling linear infinite;
  box-shadow: 0 0 5px rgba(248, 165, 194, 0.5);
}

@keyframes falling {
  to {
    transform: translateY(105vh) rotate(360deg);
  }
}

/* 设置花瓣大小和动画参数 */
.petal:nth-child(odd) {
  width: 12px;
  height: 8px;
  animation-duration: 8s;
  animation-delay: 0s;
}

.petal:nth-child(even) {
  width: 10px;
  height: 6px;
  animation-duration: 12s;
  animation-delay: 2s;
}

.petal:nth-child(3n) {
  width: 8px;
  height: 5px;
  animation-duration: 10s;
  animation-delay: 1s;
}

.petal:nth-child(5n) {
  width: 14px;
  height: 9px;
  animation-duration: 15s;
  animation-delay: 0.5s;
}

/* 随机分布花瓣 */
.petal:nth-child(1) { left: 5%; }
.petal:nth-child(2) { left: 15%; }
.petal:nth-child(3) { left: 25%; }
.petal:nth-child(4) { left: 35%; }
.petal:nth-child(5) { left: 45%; }
.petal:nth-child(6) { left: 55%; }
.petal:nth-child(7) { left: 65%; }
.petal:nth-child(8) { left: 75%; }
.petal:nth-child(9) { left: 85%; }
.petal:nth-child(10) { left: 95%; }

.petal:nth-child(11) { left: 2%; animation-delay: 1s; }
.petal:nth-child(12) { left: 12%; animation-delay: 2s; }
.petal:nth-child(13) { left: 22%; animation-delay: 3s; }
.petal:nth-child(14) { left: 32%; animation-delay: 4s; }
.petal:nth-child(15) { left: 42%; animation-delay: 5s; }
.petal:nth-child(16) { left: 52%; animation-delay: 6s; }
.petal:nth-child(17) { left: 62%; animation-delay: 7s; }
.petal:nth-child(18) { left: 72%; animation-delay: 8s; }
.petal:nth-child(19) { left: 82%; animation-delay: 9s; }
.petal:nth-child(20) { left: 92%; animation-delay: 10s; }

.petal:nth-child(21) { left: 7%; animation-delay: 0.5s; }
.petal:nth-child(22) { left: 17%; animation-delay: 1.5s; }
.petal:nth-child(23) { left: 27%; animation-delay: 2.5s; }
.petal:nth-child(24) { left: 37%; animation-delay: 3.5s; }
.petal:nth-child(25) { left: 47%; animation-delay: 4.5s; }
.petal:nth-child(26) { left: 57%; animation-delay: 5.5s; }
.petal:nth-child(27) { left: 67%; animation-delay: 6.5s; }
.petal:nth-child(28) { left: 77%; animation-delay: 7.5s; }
.petal:nth-child(29) { left: 87%; animation-delay: 8.5s; }
.petal:nth-child(30) { left: 97%; animation-delay: 9.5s; }

.petal:nth-child(31) { left: 3%; animation-delay: 2s; }
.petal:nth-child(32) { left: 13%; animation-delay: 4s; }
.petal:nth-child(33) { left: 23%; animation-delay: 6s; }
.petal:nth-child(34) { left: 33%; animation-delay: 8s; }
.petal:nth-child(35) { left: 43%; animation-delay: 10s; }
.petal:nth-child(36) { left: 53%; animation-delay: 12s; }
.petal:nth-child(37) { left: 63%; animation-delay: 14s; }
.petal:nth-child(38) { left: 73%; animation-delay: 16s; }
.petal:nth-child(39) { left: 83%; animation-delay: 18s; }
.petal:nth-child(40) { left: 93%; animation-delay: 20s; }

.petal:nth-child(41) { left: 8%; animation-delay: 1.2s; }
.petal:nth-child(42) { left: 18%; animation-delay: 2.4s; }
.petal:nth-child(43) { left: 28%; animation-delay: 3.6s; }
.petal:nth-child(44) { left: 38%; animation-delay: 4.8s; }
.petal:nth-child(45) { left: 48%; animation-delay: 6s; }
.petal:nth-child(46) { left: 58%; animation-delay: 7.2s; }
.petal:nth-child(47) { left: 68%; animation-delay: 8.4s; }
.petal:nth-child(48) { left: 78%; animation-delay: 9.6s; }
.petal:nth-child(49) { left: 88%; animation-delay: 10.8s; }
.petal:nth-child(50) { left: 98%; animation-delay: 12s; }

/* 导航栏样式 */
.navbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: linear-gradient(to right, #f78fb3, #f56b9c); /* 进一步加深导航栏背景色 */
  padding: 0 40px;
  height: 64px;
  box-shadow: 0 2px 10px rgba(245, 107, 156, 0.4);
  position: sticky;
  top: 0;
  z-index: 100;
}

.logo {
  display: flex;
  align-items: center;
}

.logo-img {
  width: 36px;
  height: 36px;
  margin-right: 12px;
}

.title {
  font-size: 1.5rem;
  font-weight: bold;
  color: #fff;
  text-shadow: 1px 1px 2px rgba(0, 0, 0, 0.2);
}

.nav-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.nav-actions .el-button {
  color: #fff;
  border-color: #fff;
  background-color: transparent;
}

.nav-actions .el-button:hover {
  background-color: rgba(255, 255, 255, 0.2);
}

.nav-actions .el-button--primary {
  background-color: #ff6b9c;
  border-color: #ff6b9c;
  box-shadow: 0 2px 6px rgba(255, 107, 156, 0.4);
}

.nav-actions .el-button--primary:hover {
  background-color: #ff4d80;
  border-color: #ff4d80;
}

/* 主容器 */
.main-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
  position: relative;
  z-index: 1;
}

/* 顶部横幅区域 */
.hero-section {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 20px;
  margin-bottom: 40px;
}

/* 轮播图区域 */
.carousel-section .el-carousel {
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 4px 15px rgba(255, 107, 156, 0.2);
}

.banner-img {
  width: 100%;
  height: 280px;
  object-fit: cover;
}

/* 公告区域 */
.notice-section {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 4px 15px rgba(255, 107, 156, 0.2);
  overflow: hidden;
  border: 1px solid #fbc6d9;
}

.notice-header {
  display: flex;
  align-items: center;
  padding: 16px 20px;
  background: linear-gradient(to right, #f78fb3, #f56b9c); /* 进一步加深公告标题背景色 */
  color: #fff;
}

.notice-icon {
  font-size: 18px;
  margin-right: 8px;
}

.notice-title {
  font-size: 1rem;
  font-weight: bold;
}

.notice-carousel {
  height: 220px;
}

.notice-item {
  display: flex;
  padding: 16px 20px;
  cursor: pointer;
  transition: background-color 0.3s ease;
  height: 100%;
  align-items: flex-start;
}

.notice-item:hover {
  background-color: #fffaf0;
}

.notice-date {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 50px;
  height: 50px;
  background: linear-gradient(to bottom, #ff6b9c, #ff4d80);
  color: white;
  border-radius: 8px;
  margin-right: 12px;
  flex-shrink: 0;
  margin-top: 4px;
}

.date-day {
  font-size: 1.2rem;
  font-weight: bold;
  line-height: 1;
}

.date-month {
  font-size: 0.7rem;
  opacity: 0.9;
}

.notice-content {
  flex: 1;
  min-width: 0;
}

.notice-item-title {
  font-size: 0.9rem;
  font-weight: 600;
  margin-bottom: 6px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-item-desc {
  font-size: 0.8rem;
  color: #666;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.notice-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 0.7rem;
}

.notice-time {
  color: #999;
}

/* 快捷功能区域 */
.quick-actions {
  margin-bottom: 40px;
}

.section-title {
  font-size: 1.5rem;
  font-weight: bold;
  color: #ff4d80;
  margin-bottom: 30px;
  padding-bottom: 10px;
  border-bottom: 2px solid #f8a5c2;
}

.action-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 20px;
}

.action-card {
  background: #fff;
  border-radius: 8px;
  padding: 24px;
  text-align: center;
  box-shadow: 0 4px 10px rgba(255, 107, 156, 0.15);
  cursor: pointer;
  transition: all 0.3s ease;
  border: 1px solid #fbc6d9;
  position: relative;
  overflow: hidden;
}

.action-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 4px;
  background: linear-gradient(to right, #f78fb3, #f56b9c); /* 进一步加深卡片顶部装饰色 */
}

.action-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 20px rgba(255, 107, 156, 0.3);
  border-color: #ff6b9c;
}

.card-icon {
  font-size: 2.5rem;
  margin-bottom: 12px;
  color: #ff6b9c;
}

.action-card h3 {
  font-size: 1.1rem;
  font-weight: bold;
  margin-bottom: 8px;
  color: #ff4d80;
}

.action-card p {
  color: #666;
  line-height: 1.5;
  font-size: 0.9rem;
}

/* 热门题目区域 */
.popular-section {
  margin-bottom: 40px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.popular-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 20px;
}

.popular-card {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 3px 8px rgba(255, 107, 156, 0.1);
  transition: all 0.3s ease;
  border: 1px solid #fbc6d9;
  position: relative; /* 作为定位父容器 */
  min-height: 130px; /* 确保有足够高度容纳内容 */
}

.popular-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 15px rgba(255, 107, 156, 0.2);
  border-color: #ff6b9c;
}

.question-type {
  display: flex;
  gap: 6px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.question-title {
  font-size: 0.95rem;
  font-weight: 600;
  color: #333;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2; /* 最多显示2行 */
  -webkit-box-orient: vertical;
  padding-right: 80px; /* 预留查看次数的空间 */
}

.question-category {
  font-size: 0.8rem;
  color: #ff6b9c;
  margin-bottom: 30px; /* 增加底部距离，避免被查看次数覆盖 */
  font-weight: 500;
}

.question-stats {
  position: absolute; /* 固定定位 */
  bottom: 16px; /* 距离底部16px */
  right: 16px; /* 距离右侧16px */
  font-size: 0.75rem;
  color: #999;
}

.view-count {
  display: flex;
  align-items: center;
  gap: 3px;
}

/* 统计数据区域 */
.stats-section {
  margin-bottom: 30px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 20px;
}

.stat-card {
  background: #fff;
  border-radius: 8px;
  padding: 24px;
  text-align: center;
  box-shadow: 0 4px 10px rgba(255, 107, 156, 0.15);
  border: 1px solid #fbc6d9;
  transition: all 0.3s ease;
  position: relative;
  overflow: hidden;
}

.stat-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 4px;
  background: linear-gradient(to right, #f78fb3, #f56b9c); /* 进一步加深统计卡片顶部装饰色 */
}

.stat-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 20px rgba(255, 107, 156, 0.3);
  border-color: #ff6b9c;
}

.stat-icon {
  font-size: 2rem;
  margin-bottom: 12px;
  color: #ff6b9c;
}

.stat-number {
  font-size: 2rem;
  font-weight: bold;
  margin-bottom: 6px;
  color: #ff4d80;
}

.stat-label {
  font-size: 0.9rem;
  color: #666;
}

/* 公告详情对话框 */
.el-dialog {
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 8px 30px rgba(255, 107, 156, 0.3);
}

.el-dialog__header {
  background: linear-gradient(to right, #fcd1df, #f7a5c2); /* 进一步加深对话框头部背景色 */
  padding: 15px 20px;
  border-bottom: 1px solid #fbc6d9;
}

.el-dialog__title {
  color: #ff4d80;
  font-weight: bold;
}

/* 按钮样式 */
.el-button {
  border-radius: 20px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .navbar {
    padding: 0 20px;
  }

  .nav-actions {
    gap: 8px;
  }

  .nav-actions .el-button {
    padding: 6px 12px;
  }

  .nav-actions .el-button span {
    display: none;
  }

  .main-container {
    padding: 16px;
  }

  .hero-section {
    grid-template-columns: 1fr;
    gap: 16px;
  }

  .carousel-section .el-carousel {
    height: 200px !important;
  }

  .banner-img {
    height: 200px !important;
  }

  .section-title {
    font-size: 1.2rem;
  }

  .action-cards {
    grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  }

  .popular-grid {
    grid-template-columns: 1fr;
  }

  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 480px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }

  .action-card {
    padding: 18px;
  }
  
  .petal:nth-child(n+20) {
    display: none;
  }
}</style>