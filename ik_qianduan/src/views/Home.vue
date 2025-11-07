<template>
  <div class="home-page">
    <!-- 花瓣飘落效果 -->
    <div class="petal-container">
      <div class="petal" v-for="i in 50" :key="'petal-' + i"></div>
    </div>
    
    <!-- 飘动表情效果 -->
    <div class="emoji-container">
      <div class="emoji" v-for="i in 20" :key="'emoji-' + i"></div>
    </div>
    
    <!-- 顶部导航栏 -->
    <div class="navbar">
      <div class="logo">
        <!--img src="../assets/logo1.png" alt="logo" class="logo-img" /-->
        <span class="title">IK智能练习室 🎓</span>
      </div>
      <div class="nav-actions">
        <el-button type="primary" @click="goToExam" icon="Document">考试入口 📝</el-button>
        <el-button @click="goToRanking" icon="Trophy">考试排行榜 🏆</el-button>
        <el-button v-if="!userInfo" @click="showLoginDialog" icon="User">
          登录/注册 🫂
        </el-button>
        <el-dropdown v-else @command="handleUserCommand">
          <el-button>
            {{ userInfo.username }}<el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="admin" v-if="userInfo.role === 'admin'">后台管理 ⚙️</el-dropdown-item>
              <el-dropdown-item command="logout">退出登录 🚪</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>

    <!-- 主体内容区域 -->
    <div class="main-container">
      <!-- 登录对话框 -->
      <el-dialog v-model="loginDialogVisible" title="用户登录 🫂" width="400px" :close-on-click-modal="false">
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
            <el-button @click="showRegisterDialog">没有账号？去注册 ✨</el-button>
            <el-button type="primary" @click="handleLogin" :loading="loginLoading">登录 🚀</el-button>
            <el-button @click="loginDialogVisible = false">取消 ❌</el-button>
          </div>
        </template>
      </el-dialog>

      <!-- 注册对话框 -->
      <el-dialog v-model="registerDialogVisible" title="用户注册 ✨" width="400px" :close-on-click-modal="false">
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
              <el-option label="学生 📚" value="student" />
              <el-option label="教师 👨‍🏫" value="teacher" />
            </el-select>
          </el-form-item>
        </el-form>
        <template #footer>
          <div class="dialog-footer">
            <el-button @click="showLoginDialog">已有账号？去登录 🫂</el-button>
            <el-button type="primary" @click="handleRegister" :loading="registerLoading">注册 🎉</el-button>
            <el-button @click="registerDialogVisible = false">取消 ❌</el-button>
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
                <div class="banner-overlay">
                  <h3 class="banner-title">{{ banner.title }}</h3>
                  <p class="banner-desc">{{ banner.description }}</p>
                </div>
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
            <span class="notice-title">系统公告 📢</span>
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
                    <h4 class="notice-item-title">{{ notice.title }} 📌</h4>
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
        <h2 class="section-title">快捷功能 ⚡</h2>
        <div class="action-cards">
          <div class="action-card" @click="goToExam">
            <el-icon class="card-icon exam-icon">
              <Document />
            </el-icon>
            <h3>智能考试 📝</h3>
            <p>AI智能出题，自动批阅，精准评估学习效果</p>
          </div>
          <div class="action-card" @click="goToPractice">
            <el-icon class="card-icon practice-icon">
              <Edit />
            </el-icon>
            <h3>智能刷题 ✏️</h3>
            <p>AI推荐题目，个性化练习，智能分析弱项</p>
          </div>
          <div class="action-card" @click="goToRanking">
            <el-icon class="card-icon ranking-icon">
              <Trophy />
            </el-icon>
            <h3>学习排行 🏆</h3>
            <p>查看学习排名，与同学竞争，激发学习动力</p>
          </div>
         <div class="action-card" @click="goToAiSearch">
            <el-icon class="card-icon analysis-icon">
              <DataAnalysis />
            </el-icon>
            <h3>AI拍题 📷</h3>
            <p>拍照识别题目，AI智能解题，详细步骤解析</p>
          </div>
          <div class="action-card" @click="goToVideos">
            <el-icon class="card-icon video-icon">
              <VideoPlay />
            </el-icon>
            <h3>视频百科 🎬</h3>
            <p>技术点讲解视频，分类学习，互动点赞分享</p>
          </div>
        </div>
      </div>

      <!-- 热门题目推荐 -->
      <div class="popular-section">
        <div class="section-header">
          <h2 class="section-title">热门题目 🔥</h2>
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
            <h4 class="question-title">{{ question.title }} </h4>
            <p class="question-category">{{ question.categoryName }} </p>
            <div class="question-stats">
              <span class="view-count"><el-icon><View /></el-icon> {{ question.viewCount || 0 }}次查看 </span>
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
              <p class="stat-label">题目总数 📚</p>
            </div>
          </div>
          <div class="stat-card">
            <el-icon class="stat-icon">
              <User />
            </el-icon>
            <div class="stat-content">
              <h3 class="stat-number">{{ stats.userCount || 0 }}</h3>
              <p class="stat-label">用户总数 👥</p>
            </div>
          </div>
          <div class="stat-card">
            <el-icon class="stat-icon">
              <Files />
            </el-icon>
            <div class="stat-content">
              <h3 class="stat-number">{{ stats.examCount || 0 }}</h3>
              <p class="stat-label">考试场次 📅</p>
            </div>
          </div>
          <div class="stat-card">
            <el-icon class="stat-icon">
              <TrendCharts />
            </el-icon>
            <div class="stat-content">
              <h3 class="stat-number">{{ stats.todayExamCount || 0 }}</h3>
              <p class="stat-label">今日考试 ✨</p>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 管理员登录对话框 -->
    <el-dialog v-model="adminLoginVisible" title="管理员登录 ⚙️" width="400px" :close-on-click-modal="false">
      <el-form :model="adminLoginForm" :rules="adminLoginRules" ref="adminLoginFormRef" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="adminLoginForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="adminLoginForm.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adminLoginVisible = false">取消 ❌</el-button>
        <el-button type="primary" @click="handleAdminLogin" :loading="adminLoginLoading">登录 🚀</el-button>
      </template>
    </el-dialog>

    <!-- 公告详情对话框 -->
    <el-dialog v-model="noticeDetailVisible" :title="selectedNotice?.title + ' 📌'" width="600px">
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
const bannerList = ref([
  {
    id: 1,
    title: '智能AI生成题目 🤖',
    description: '利用先进AI技术，快速生成高质量考试题目',
    imageUrl: '/api/banners/ai-generate.jpg',
    linkUrl: '/ai-generate',
    isActive: true
  },
  {
    id: 2,
    title: '海量题库资源 📖',
    description: '覆盖多个学科领域，题目类型丰富多样',
    imageUrl: '/api/banners/question-bank.jpg',
    linkUrl: '/practice',
    isActive: true
  },
  {
    id: 3,
    title: '智能学习分析 📊',
    description: '详细的答题报告，帮助您精准提升',
    imageUrl: '/api/banners/analysis.jpg',
    linkUrl: '/analysis',
    isActive: true
  }
])

// 公告数据
const noticeList = ref([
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
])

// 热门题目数据
const popularQuestions = ref([
  {
    id: 1,
    title: 'Vue3中setup函数的返回值可以是什么类型',
    categoryName: '前端开发',
    type: 'CHOICE',
    difficulty: 'MEDIUM',
    viewCount: 128
  },
  {
    id: 2,
    title: 'JavaScript中的闭包是如何形成的',
    categoryName: '前端开发',
    type: 'TEXT',
    difficulty: 'HARD',
    viewCount: 96
  },
  {
    id: 3,
    title: 'CSS的flex布局中justify-content属性默认值是flex-start',
    categoryName: '前端开发',
    type: 'JUDGE',
    difficulty: 'EASY',
    viewCount: 156
  },
  {
    id: 4,
    title: 'HTTP状态码403表示什么含义',
    categoryName: '计算机网络',
    type: 'CHOICE',
    difficulty: 'MEDIUM',
    viewCount: 112
  },
  {
    id: 5,
    title: 'React的生命周期中componentDidMount会在什么时机执行',
    categoryName: '前端开发',
    type: 'TEXT',
    difficulty: 'MEDIUM',
    viewCount: 89
  },
  {
    id: 6,
    title: 'Python中的列表推导式可以替代for循环和if判断的组合',
    categoryName: '后端开发',
    type: 'JUDGE',
    difficulty: 'EASY',
    viewCount: 134
  }
])

// 统计数据
const stats = ref({
  questionCount: 1286,
  userCount: 532,
  examCount: 289,
  todayExamCount: 36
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
          ElMessage.success('登录成功 🎉')
          loginDialogVisible.value = false
          loginForm.username = ''
          loginForm.password = ''
        } else {
          ElMessage.error(res.message || '登录失败 ❌')
        }
      } catch (error) {
        if (error.response?.data?.message) {
          const msg = error.response.data.message
          if (msg.includes('账号已被封禁')) {
            ElMessage.error('账号已被封禁，请联系管理员 ❌')
          } else {
            ElMessage.error(msg)
          }
        } else {
          ElMessage.error('登录失败，账号密码可能存在错误，请重试！ ❌')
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
          ElMessage.success('注册成功，请登录 🎉')
          registerDialogVisible.value = false
          registerForm.username = ''
          registerForm.realName = ''
          registerForm.password = ''
          registerForm.confirmPassword = ''
          registerForm.role = ''
          loginDialogVisible.value = true
        } else {
          ElMessage.error(res.message || '注册失败 ❌')
        }
      } catch (e) {
        ElMessage.error('注册失败：' + (e.response?.data?.message || e.message) + ' ❌')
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
  ElMessageBox.confirm('确定要退出登录吗？ 🚪', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    localStorage.removeItem('userInfo')
    userInfo.value = null
    ElMessage.success('已退出登录 ✅')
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
    if (res.data && res.data.length > 0) {
      bannerList.value = res.data.map(item => ({
        ...item,
        title: item.title + (item.title.includes('AI') ? ' 🤖' : item.title.includes('题库') ? ' 📖' : ' 📊')
      }))
    }
  } catch (error) {
    console.log('轮播图数据获取失败，使用默认数据')
  }
}

// 获取公告数据
const getNoticeList = async () => {
  try {
    const res = await request.get('/api/notices/latest', { params: { limit: 5 } })
    if (res.data && res.data.length > 0) {
      noticeList.value = res.data
    }
  } catch (error) {
    console.log('公告数据获取失败，使用默认数据')
  }
}

// 获取热门题目
const getPopularQuestions = async () => {
  try {
    const res = await request.get('/api/questions/popular', { params: { size: 6 } })
    if (res.data && res.data.length > 0) {
      popularQuestions.value = res.data
    }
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
    }
  } catch (error) {
    console.log('统计数据获取失败，使用默认数据')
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
        ElMessage.success('登录成功，正在跳转到管理员后台... 🎉')
        adminLoginVisible.value = false
        adminLoginForm.username = ''
        adminLoginForm.password = ''
        router.push('/admin')
      } catch (e) {
        ElMessage.error('管理员登录失败 ❌')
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
  initPetals()
  initEmojis() // 初始化飘动表情
})

// 初始化花瓣
const initPetals = () => {
  const petals = document.querySelectorAll('.petal')
  petals.forEach(petal => {
    // 随机水平位置
    const left = Math.random() * 100
    petal.style.left = `${left}%`
    // 随机动画延迟
    const delay = Math.random() * 20
    petal.style.animationDelay = `${delay}s`
    // 随机透明度
    const opacity = 0.4 + Math.random() * 0.6
    petal.style.opacity = opacity
    // 随机旋转角度
    const rotate = Math.random() * 360
    petal.style.transform = `rotate(${rotate}deg)`
  })
}

// 初始化飘动表情
const initEmojis = () => {
  // 学习相关的表情集合
  const emojis = ['📚', '✏️', '📝', '🔤', '🧮', '🔢', '📐', '🔬', '📊', '💡', '🧠', '🎯', '🌟', '📈', '📌', '🔑', '📎', '🔖', '📁', '📂'];
  
  const emojiElements = document.querySelectorAll('.emoji')
  emojiElements.forEach(emoji => {
    // 随机选择表情
    const randomEmoji = emojis[Math.floor(Math.random() * emojis.length)]
    emoji.textContent = randomEmoji
    
    // 随机水平位置
    const left = Math.random() * 100
    emoji.style.left = `${left}%`
    
    // 随机动画延迟
    const delay = Math.random() * 20
    emoji.style.animationDelay = `${delay}s`
    
    // 随机大小
    const size = 16 + Math.random() * 16
    emoji.style.fontSize = `${size}px`
    
    // 随机旋转角度
    const rotate = Math.random() * 360
    emoji.style.transform = `rotate(${rotate}deg)`
    
    // 随机不透明度
    const opacity = 0.6 + Math.random() * 0.3
    emoji.style.opacity = opacity
  })
}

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

/* 花瓣飘落效果 */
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
  transition: all 0.3s ease;
}

/* 飘动表情效果 */
.emoji-container {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 0;
}

.emoji {
  position: absolute;
  top: -30px;
  font-size: 20px;
  animation: falling linear infinite;
  opacity: 0.8;
  text-shadow: 0 1px 2px rgba(0,0,0,0.1);
  transition: all 0.3s ease;
}

/* 飘落动画（同时适用于花瓣和表情） */
@keyframes falling {
  0% {
    transform: translateY(0) rotate(0deg) translateX(0);
    opacity: 0.7;
  }
  25% {
    transform: translateY(25vh) rotate(90deg) translateX(10px);
    opacity: 0.6;
  }
  50% {
    transform: translateY(50vh) rotate(180deg) translateX(-10px);
    opacity: 0.5;
  }
  75% {
    transform: translateY(75vh) rotate(270deg) translateX(5px);
    opacity: 0.4;
  }
  100% {
    transform: translateY(105vh) rotate(360deg) translateX(-5px);
    opacity: 0.3;
  }
}

/* 花瓣大小和动画参数 */
.petal:nth-child(odd) {
  width: 12px;
  height: 8px;
  animation-duration: 8s;
}

.petal:nth-child(even) {
  width: 10px;
  height: 6px;
  animation-duration: 12s;
}

.petal:nth-child(3n) {
  width: 8px;
  height: 5px;
  animation-duration: 10s;
}

.petal:nth-child(5n) {
  width: 14px;
  height: 9px;
  animation-duration: 15s;
}

/* 表情动画参数（与花瓣错开时间） */
.emoji:nth-child(odd) {
  animation-duration: 14s;
}

.emoji:nth-child(even) {
  animation-duration: 18s;
}

.emoji:nth-child(3n) {
  animation-duration: 16s;
}

.emoji:nth-child(5n) {
  animation-duration: 20s;
}

/* 导航栏样式 */
.navbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: linear-gradient(to right, #f78fb3, #f56b9c);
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
  border-color: #fff;
  box-shadow: 0 2px 6px rgba(255, 107, 156, 0.4);
}

.nav-actions .el-button--primary:hover {
  background-color: #ff4d80;
  border-color: #fff;
}

/* 主容器 */
.main-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
  position: relative;
  z-index: 1;
  padding-top: 30px;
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

.banner-item {
  position: relative;
  width: 100%;
  height: 100%;
}

.banner-img {
  width: 100%;
  height: 280px;
  object-fit: cover;
}

/* 轮播图文字叠加层 */
.banner-overlay {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 100%;
  padding: 20px;
  background: linear-gradient(to top, rgba(0,0,0,0.7), transparent);
  color: #fff;
}

.banner-title {
  font-size: 1.2rem;
  font-weight: bold;
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.banner-desc {
  font-size: 0.9rem;
  opacity: 0.9;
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
  background: linear-gradient(to right, #f78fb3, #f56b9c);
  color: #fff;
}

.notice-icon {
  font-size: 18px;
  margin-right: 8px;
}

.notice-title {
  font-size: 1rem;
  font-weight: bold;
  display: flex;
  align-items: center;
  gap: 8px;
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
  display: flex;
  align-items: center;
  gap: 6px;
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

/*登录对话框*/
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 0;
}

.dialog-footer .el-button {
  min-width: 80px;
  padding: 8px 16px;
  font-size: 14px;
}

.dialog-footer .el-button:first-child {
  background-color: transparent;
  border-color: #dcdfe6;
  color: #606266;
}

.dialog-footer .el-button:last-child {
  margin-left: auto;
}

/* 修改注册对话框底部按钮布局 */
.register-dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 0;
}

.register-dialog-footer .el-button {
  min-width: 80px;
  padding: 8px 16px;
  font-size: 14px;
}

.register-dialog-footer .el-button:first-child {
  background-color: transparent;
  border-color: #dcdfe6;
  color: #606266;
}

.register-dialog-footer .el-button:last-child {
  margin-left: auto;
}

/* 响应式调整 */
@media (max-width: 480px) {
  .dialog-footer,
  .register-dialog-footer {
    flex-direction: column;
    gap: 8px;
    padding: 12px 0;
  }
  
  .dialog-footer .el-button,
  .register-dialog-footer .el-button {
    width: 100%;
    min-width: auto;
    padding: 8px 12px;
    font-size: 13px;
  }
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
  display: flex;
  align-items: center;
  gap: 10px;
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
  background: linear-gradient(to right, #f78fb3, #f56b9c);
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
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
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
  position: relative;
  min-height: 130px;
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
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  padding-right: 80px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.question-category {
  font-size: 0.8rem;
  color: #ff6b9c;
  margin-bottom: 30px;
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 6px;
}

.question-stats {
  position: absolute;
  bottom: 16px;
  right: 16px;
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
  background: linear-gradient(to right, #f78fb3, #f56b9c);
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
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

/* 公告详情对话框 */
.el-dialog {
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 8px 30px rgba(255, 107, 156, 0.3);
}

.el-dialog__header {
  background: linear-gradient(to right, #fcd1df, #f7a5c2);
  padding: 15px 20px;
  border-bottom: 1px solid #fbc6d9;
}

.el-dialog__title {
  color: #ff4d80;
  font-weight: bold;
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 按钮样式 */
.el-button {
  border-radius: 20px;
  display: flex;
  align-items: center;
  gap: 6px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .navbar {
    padding: 0 20px;
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
    height: auto;
    padding-top: 12px;
    padding-bottom: 12px;
  }

  .logo {
    margin-bottom: 12px;
    align-self: center;
  }

  .title {
    font-size: 1.2rem;
  }

  .nav-actions {
    width: 100%;
    justify-content: center;
    flex-wrap: wrap;
    gap: 8px;
  }

  .nav-actions .el-button {
    padding: 6px 12px;
    min-width: auto;
    flex: 1;
    font-size: 12px;
  }

  .main-container {
    padding: 16px;
    padding-top: 25px;
  }

  .hero-section {
    grid-template-columns: 1fr;
    gap: 16px;
    margin-top: 20px;
  }

  .carousel-section .el-carousel {
    height: 180px !important;
  }

  .banner-img {
    height: 180px !important;
  }

  .section-title {
    font-size: 1.2rem;
    margin-bottom: 24px;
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

  .card-icon {
    font-size: 2rem;
  }

  .action-card h3 {
    font-size: 1rem;
  }

  .action-card p {
    font-size: 0.8rem;
  }

  /* 减少小屏幕上的元素数量 */
  .petal:nth-child(n+20) {
    display: none;
  }
  .emoji:nth-child(n+10) {
    display: none;
  }
  .navbar {
    padding: 10px 15px;
  }
  
  .title {
    font-size: 1.1rem;
  }
  
  .nav-actions {
    gap: 6px;
  }
  
  .nav-actions .el-button {
    padding: 5px 8px;
    font-size: 11px;
  }
  
  .main-container {
    padding: 12px;
    padding-top: 20px;
  }
  
  .hero-section {
    margin-top: 15px;
  }
}
</style>