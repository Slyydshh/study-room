<template>
  <div class="exam-start-container">
    <!-- 装饰性元素 -->
    <div class="decoration-circle circle-1"></div>
    <div class="decoration-circle circle-2"></div>
    <div class="decoration-circle circle-3"></div>
    <div class="decoration-circle circle-4"></div>
    <div class="decoration-circle circle-5"></div>
    
    <!-- 星星装饰 --> 
    <div class="star star-1">⭐</div>
    <div class="star star-2">🌟</div>
    <div class="star star-3">✨</div>
    <div class="star star-4">⭐</div>
    <div class="star star-5">🌟</div>
    <div class="star star-6">✨</div>
    
    <!-- 云朵装饰 -->
    <div class="cloud cloud-1">☁️</div>
    <div class="cloud cloud-2">☁️</div>
    <div class="cloud cloud-3">☁️</div>
    
    <div class="exam-start-card">
      <div class="card-header">
        <div class="emoji-badge">📝</div>
        <h2 class="title">开始考试啦 ~</h2>
        <p class="subtitle">请填写您的信息开始愉快的考试之旅</p>
      </div>
      
      <div class="paper-info" v-if="paperInfo">
        <div class="paper-header">
          <div class="paper-emoji">📄</div>
          <h3 class="paper-name">{{ paperInfo.name }}</h3>
        </div>
        <p class="paper-description">{{ paperInfo.description || '这份试卷还没有描述哦~' }}</p>
        <div class="paper-meta">
          <div class="meta-item">
            <div class="meta-icon">❓</div>
            <div class="meta-content">
              <span class="meta-label">题目数量</span>
              <span class="meta-value">{{ paperInfo.questionCount }} 道</span>
            </div>
          </div>
          <div class="meta-item">
            <div class="meta-icon">🏆</div>
            <div class="meta-content">
              <span class="meta-label">总分</span>
              <span class="meta-value">{{ paperInfo.totalScore }} 分</span>
            </div>
          </div>
          <div class="meta-item">
            <div class="meta-icon">⏰</div>
            <div class="meta-content">
              <span class="meta-label">考试时长</span>
              <span class="meta-value">{{ paperInfo.duration }} 分钟</span>
            </div>
          </div>
        </div>
      </div>

      <el-form 
        ref="formRef" 
        :model="form" 
        :rules="rules" 
        class="exam-form"
        @submit.prevent="handleStartExam"
      >
        <el-form-item label="考生姓名" prop="studentName">
          <el-input 
            v-model="form.studentName" 
            placeholder="请输入您的姓名"
            size="large"
            maxlength="20"
            show-word-limit
            class="custom-input"
          />
        </el-form-item>

        <el-form-item>
          <el-button 
            type="primary" 
            size="large" 
            @click="handleStartExam" 
            :loading="loading"
            class="start-button"
          >
            <span v-if="!loading">✨ 开始考试</span>
            <span v-else>🚀 准备中...</span>
          </el-button>
        </el-form-item>
      </el-form>

      <div class="exam-rules">
        <div class="rules-header">
          <div class="rules-emoji">⚠️</div>
          <h4>考试规则</h4>
        </div>
        <ul>
          <li class="rule-item">
            <span class="checkmark">✓</span>
            请确保网络连接稳定
          </li>
          <li class="rule-item">
            <span class="checkmark">✓</span>
            考试过程中请勿切换窗口或刷新页面
          </li>
          <li class="rule-item">
            <span class="checkmark">✓</span>
            考试时间到后将自动交卷
          </li>
          <li class="rule-item">
            <span class="checkmark">✓</span>
            提交后将无法修改答案
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getPaperById } from '../api/paper.js'
import { startExam } from '../api/exam.js'

const route = useRoute()
const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
const paperInfo = ref(null)

// 表单数据
const form = ref({
  studentName: '' // 考生姓名
})

// 表单验证规则
const rules = {
  studentName: [
    { required: true, message: '请输入考生姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名长度在 2 到 20 个字符', trigger: 'blur' }
  ]
}

// 获取试卷信息
const getPaperInfo = async () => {
  try {
    const paperId = route.params.paperId
    const res = await getPaperById(paperId)
    paperInfo.value = res.data
  } catch (error) {
    ElMessage.error('获取试卷信息失败')
    router.push('/exam/list')
  }
}

// 开始考试
const handleStartExam = async () => {
  try {
    // 验证表单
    await formRef.value.validate()
    
    loading.value = true
    const paperId = route.params.paperId
    
    // 调用开始考试API
    const res = await startExam(paperId, form.value.studentName)
    
    ElMessage.success('考试创建成功，正在跳转...')
    
    // 跳转到考试页面
    router.push(`/exam/${res.data.id}`)
  } catch (error) {
    if (error.message) {
      ElMessage.error(error.message)
    } else {
      ElMessage.error('开始考试失败，请稍后重试')
    }
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  getPaperInfo()
})
</script>

<style scoped>
.exam-start-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #ffb6c1, #ffd3e0, #d8bfd8, #e6e6fa, #c9e9ff);
  background-size: 500% 500%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  animation: gradientAnimation 20s ease infinite;
  position: relative;
  overflow: hidden;
}

@keyframes gradientAnimation {
  0% {
    background-position: 0% 50%;
  }
  25% {
    background-position: 100% 50%;
  }
  50% {
    background-position: 100% 100%;
  }
  75% {
    background-position: 0% 100%;
  }
  100% {
    background-position: 0% 50%;
  }
}

/* 装饰性圆形元素 */
.decoration-circle {
  position: absolute;
  border-radius: 50%;
  opacity: 0.6;
  z-index: 0;
}

.circle-1 {
  width: 200px;
  height: 200px;
  background: linear-gradient(45deg, #ff9a9e, #fad0c4);
  top: 10%;
  left: 5%;
  animation: float 8s ease-in-out infinite;
}

.circle-2 {
  width: 150px;
  height: 150px;
  background: linear-gradient(45deg, #a1c4fd, #c2e9fb);
  bottom: 15%;
  right: 10%;
  animation: float 6s ease-in-out infinite reverse;
}

.circle-3 {
  width: 100px;
  height: 100px;
  background: linear-gradient(45deg, #ffecd2, #fcb69f);
  top: 20%;
  right: 15%;
  animation: float 7s ease-in-out infinite;
}

.circle-4 {
  width: 120px;
  height: 120px;
  background: linear-gradient(45deg, #d4fc79, #96e6a1);
  bottom: 25%;
  left: 12%;
  animation: float 9s ease-in-out infinite reverse;
}

.circle-5 {
  width: 80px;
  height: 80px;
  background: linear-gradient(45deg, #a18cd1, #fbc2eb);
  top: 15%;
  right: 25%;
  animation: float 5s ease-in-out infinite;
}

@keyframes float {
  0% {
    transform: translate(0, 0) rotate(0deg);
  }
  25% {
    transform: translate(15px, 20px) rotate(90deg);
  }
  50% {
    transform: translate(30px, 0) rotate(180deg);
  }
  75% {
    transform: translate(15px, -20px) rotate(270deg);
  }
  100% {
    transform: translate(0, 0) rotate(360deg);
  }
}

/* 星星装饰 */
.star {
  position: absolute;
  font-size: 24px;
  z-index: 0;
  animation: twinkle 3s infinite;
}

.star-1 {
  top: 10%;
  left: 20%;
  animation-delay: 0s;
}

.star-2 {
  top: 25%;
  right: 20%;
  animation-delay: 1s;
}

.star-3 {
  bottom: 30%;
  left: 15%;
  animation-delay: 2s;
}

.star-4 {
  bottom: 20%;
  right: 25%;
  animation-delay: 0.5s;
}

.star-5 {
  top: 15%;
  left: 10%;
  animation-delay: 1.5s;
}

.star-6 {
  top: 35%;
  right: 10%;
  animation-delay: 2.5s;
}

@keyframes twinkle {
  0%, 100% {
    opacity: 0.5;
    transform: scale(1);
  }
  50% {
    opacity: 1;
    transform: scale(1.3);
  }
}

/* 云朵装饰 */
.cloud {
  position: absolute;
  font-size: 40px;
  z-index: 0;
  opacity: 0.7;
  animation: floatCloud 25s linear infinite;
}

.cloud-1 {
  top: 5%;
  left: -5%;
  animation-duration: 25s;
}

.cloud-2 {
  top: 30%;
  right: -5%;
  animation-duration: 30s;
  animation-delay: 5s;
}

.cloud-3 {
  bottom: 10%;
  left: -5%;
  animation-duration: 35s;
  animation-delay: 10s;
}

@keyframes floatCloud {
  0% {
    transform: translateX(0);
  }
  100% {
    transform: translateX(110vw);
  }
}

.exam-start-card {
  background: rgba(255, 255, 255, 0.92);
  border-radius: 24px;
  box-shadow: 0 25px 50px rgba(0, 0, 0, 0.15);
  padding: 45px;
  max-width: 650px;
  width: 100%;
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.5);
  position: relative;
  z-index: 1;
  overflow: hidden;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.exam-start-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 30px 60px rgba(0, 0, 0, 0.2);
}

.exam-start-card::before {
  content: "";
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle, rgba(255,255,255,0.4) 0%, rgba(255,255,255,0) 70%);
  transform: rotate(30deg);
  pointer-events: none;
}

.card-header {
  text-align: center;
  margin-bottom: 35px;
  position: relative;
}

.emoji-badge {
  font-size: 48px;
  margin-bottom: 15px;
  animation: bounce 2s infinite;
}

@keyframes bounce {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-15px);
  }
}

.title {
  font-size: 32px;
  color: #ff6b9d;
  margin: 0 0 12px;
  font-weight: 800;
  font-family: 'Comic Sans MS', 'PingFang SC', 'Microsoft YaHei', sans-serif;
  text-shadow: 2px 2px 4px rgba(0, 0, 0, 0.1);
}

.subtitle {
  color: #888;
  margin: 0;
  font-size: 18px;
  font-weight: 500;
}

.paper-info {
  background: linear-gradient(135deg, #fff0f5, #f8f3ff);
  border-radius: 20px;
  padding: 30px;
  margin-bottom: 35px;
  border: 2px solid #ffd3e0;
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.08);
  position: relative;
  overflow: hidden;
  transition: transform 0.3s ease;
}

.paper-info:hover {
  transform: scale(1.02);
}

.paper-info::before {
  content: "";
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 8px;
  background: linear-gradient(to right, #ffb6c1, #ffd3e0, #d8bfd8, #e6e6fa);
}

.paper-header {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
}

.paper-emoji {
  font-size: 28px;
  margin-right: 15px;
}

.paper-name {
  font-size: 24px;
  color: #ff6b9d;
  margin: 0;
  font-weight: 700;
}

.paper-description {
  color: #666;
  margin: 0 0 25px;
  line-height: 1.7;
  font-size: 16px;
  padding-left: 10px;
  border-left: 3px solid #ffb6c1;
}

.paper-meta {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 20px;
}

.meta-item {
  display: flex;
  align-items: center;
  background: rgba(255, 255, 255, 0.8);
  border-radius: 16px;
  padding: 18px;
  box-shadow: 0 5px 15px rgba(0, 0, 0, 0.05);
  transition: all 0.3s ease;
  border: 1px solid #ffe6ee;
}

.meta-item:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.1);
  background: rgba(255, 255, 255, 1);
}

.meta-icon {
  font-size: 28px;
  margin-right: 15px;
  filter: drop-shadow(2px 2px 2px rgba(0,0,0,0.1));
}

.meta-content {
  display: flex;
  flex-direction: column;
}

.meta-label {
  font-size: 14px;
  color: #999;
  margin-bottom: 5px;
  font-weight: 500;
}

.meta-value {
  font-size: 18px;
  font-weight: 700;
  color: #ff6b9d;
}

.exam-form {
  margin-bottom: 35px;
}

.custom-input :deep(.el-input__wrapper) {
  border-radius: 16px;
  box-shadow: 0 0 0 2px #ffd3e0 inset;
  background-color: #fff9fb;
  transition: all 0.3s ease;
  height: 50px;
}

.custom-input :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 3px #ff9ec0 inset;
  background-color: #fff;
}

.custom-input :deep(.el-input__inner) {
  font-size: 16px;
  color: #ff6b9d;
  font-weight: 500;
}

.start-button {
  width: 100%;
  border-radius: 16px;
  background: linear-gradient(135deg, #ff9ec0, #ffb6c1, #ffc9d9);
  border: none;
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 1px;
  height: 55px;
  transition: all 0.4s ease;
  box-shadow: 0 8px 25px rgba(255, 110, 157, 0.4);
  color: white;
  position: relative;
  overflow: hidden;
}

.start-button::before {
  content: "";
  position: absolute;
  top: 0;
  left: -100%;
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.4), transparent);
  transition: 0.5s;
}

.start-button:hover {
  transform: translateY(-5px);
  box-shadow: 0 12px 30px rgba(255, 110, 157, 0.6);
}

.start-button:hover::before {
  left: 100%;
}

.start-button:active {
  transform: translateY(0);
}

.exam-rules {
  background: linear-gradient(135deg, #fff8e1, #fff0f5);
  border: 2px solid #ffd3e0;
  border-radius: 20px;
  padding: 25px;
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.08);
  transition: transform 0.3s ease;
}

.exam-rules:hover {
  transform: scale(1.01);
}

.rules-header {
  display: flex;
  align-items: center;
  margin-bottom: 20px;
}

.rules-emoji {
  font-size: 24px;
  margin-right: 12px;
}

.exam-rules h4 {
  color: #ff6b9d;
  margin: 0;
  font-size: 22px;
  font-weight: 700;
}

.exam-rules ul {
  margin: 0;
  padding-left: 0;
  list-style: none;
}

.rule-item {
  margin-bottom: 15px;
  line-height: 1.6;
  display: flex;
  align-items: center;
  color: #555;
  font-size: 16px;
  padding: 12px;
  background: rgba(255, 255, 255, 0.6);
  border-radius: 12px;
  transition: all 0.3s ease;
}

.rule-item:hover {
  background: rgba(255, 255, 255, 0.9);
  transform: translateX(5px);
}

.rule-item:last-child {
  margin-bottom: 0;
}

.checkmark {
  color: #4caf50;
  font-weight: bold;
  margin-right: 12px;
  font-size: 18px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .exam-start-card {
    padding: 30px 20px;
  }
  
  .title {
    font-size: 26px;
  }
  
  .subtitle {
    font-size: 16px;
  }
  
  .paper-meta {
    grid-template-columns: 1fr;
  }
  
  .meta-item {
    padding: 15px;
  }
  
  .paper-info {
    padding: 20px;
  }
  
  .exam-rules {
    padding: 20px;
  }
  
  .decoration-circle,
  .star,
  .cloud {
    display: none;
  }
}
</style>