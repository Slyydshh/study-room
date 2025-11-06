<template>
  <div class="background-container"></div>
  <!-- 樱花背景装饰 -->
  <div class="sakura sakura-1">🌸</div>
  <div class="sakura sakura-2">🌸</div>
  <div class="sakura sakura-3">🌸</div>
  <div class="sakura sakura-4">🌸</div>
  <div class="sakura sakura-5">🌸</div>
  <div class="sakura sakura-6">🌸</div>
  <div class="sakura sakura-7">🌸</div>
  <div class="sakura sakura-8">🌸</div>
  <div class="sakura sakura-9">🌸</div>
  <div class="sakura sakura-10">🌸</div>
  <div class="sakura sakura-11">🌸</div>
  <div class="sakura sakura-12">🌸</div>
  
  <!-- 樱花飘落动画 -->
  <div class="sakura-falling sakura-falling-1">🌸</div>
  <div class="sakura-falling sakura-falling-2">🌸</div>
  <div class="sakura-falling sakura-falling-3">🌸</div>
  <div class="sakura-falling sakura-falling-4">🌸</div>
  <div class="sakura-falling sakura-falling-5">🌸</div>
  <div class="sakura-falling sakura-falling-6">🌸</div>
  
  <div class="page-wrapper">
    <div class="side-background left-side"></div>
    <div class="main-content">
      <!-- 在中间内容区域添加樱花装饰 -->
      <div class="sakura-main sakura-main-1">🌸</div>
      <div class="sakura-main sakura-main-2">🌸</div>
      <div class="sakura-main sakura-main-3">🌸</div>
      <div class="sakura-main sakura-main-4">🌸</div>
      
      <div class="page-header">
        <el-page-header @back="goBack" title="返回" content="选择试卷开始考试" class="custom-header" />
      </div>

      <div class="header-title">
        <div class="emoji-badge">📚</div>
        <h1 class="main-title">试卷列表</h1>
        <p class="subtitle">选择您要参加的考试试卷</p>
      </div>

      <div class="toolbar">
        <el-input 
          v-model="searchKeyword" 
          placeholder="按试卷名称搜索" 
          class="search-input custom-search"
          clearable
          @clear="fetchPublishedPapers"
          @keyup.enter="handleSearch"
        >
          <template #prepend>
            <el-icon><Search /></el-icon>
          </template>
          <template #append>
            <el-button :icon="Search" @click="handleSearch" class="search-button">搜索</el-button>
          </template>
        </el-input>
      </div>

      <div class="paper-list-vertical" v-loading="loading">
        <div v-if="paperList.length > 0" class="list-content">
          <div 
            v-for="paper in paperList" 
            :key="paper.id" 
            class="paper-item"
          >
            <div class="paper-emoji">📝</div>
            <div class="paper-info">
              <h3 class="paper-name">{{ paper.name }}</h3>
              <p class="paper-description">{{ paper.description || '这份试卷还没有描述哦~' }}</p>
              <div class="paper-meta">
                <div class="meta-item">
                  <div class="meta-icon">❓</div>
                  <div class="meta-text">
                    <span class="meta-label">题目数量</span>
                    <span class="meta-value">{{ paper.questionCount }} 道</span>
                  </div>
                </div>
                <div class="meta-item">
                  <div class="meta-icon">🏆</div>
                  <div class="meta-text">
                    <span class="meta-label">总分</span>
                    <span class="meta-value">{{ paper.totalScore }} 分</span>
                  </div>
                </div>
                <div class="meta-item">
                  <div class="meta-icon">⏰</div>
                  <div class="meta-text">
                    <span class="meta-label">考试时长</span>
                    <span class="meta-value">{{ paper.duration }} 分钟</span>
                  </div>
                </div>
              </div>
            </div>
            <div class="paper-actions">
              <el-button type="primary" size="large" @click="handleStartExam(paper.id)" :loading="startingExamId === paper.id" class="start-button">
                <span v-if="!(startingExamId === paper.id)">✨ 开始考试</span>
                <span v-else>🚀 准备中...</span>
              </el-button>
            </div>
          </div>
        </div>
        <div v-else class="empty-state">
          <el-empty description="暂无已发布的试卷或未找到匹配项" />
          <div class="empty-emoji">😔</div>
        </div>
      </div>
    </div>
    <div class="side-background right-side"></div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getPapers } from '../api/paper.js'
import { startExam } from '../api/exam.js'
import { Search, CollectionTag, TrophyBase, Timer } from '@element-plus/icons-vue'

const router = useRouter()
const loading = ref(false)
const paperList = ref([])
const searchKeyword = ref('')
const startingExamId = ref(null);

const fetchPublishedPapers = async () => {
  loading.value = true
  try {
    const params = { 
      status: 'PUBLISHED',
      name: searchKeyword.value
    }
    const res = await getPapers(params)
    paperList.value = res.data
  } catch (error) {
    ElMessage.error('获取试卷列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  fetchPublishedPapers()
}

const handleStartExam = async (paperId) => {
  // 跳转到考试开始页面，让用户输入姓名
  router.push(`/exam/start/${paperId}`)
}

const goBack = () => {
  router.back()
}

onMounted(() => {
  fetchPublishedPapers()
})
</script>

<style>
.background-container {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #ffefef, #f8e3e3, #fce4ec);
  background-size: 400% 400%;
  animation: gradientBG 15s ease infinite;
  z-index: -1;
}

/* 樱花装饰元素 */
.sakura {
  position: fixed;
  font-size: 24px;
  z-index: 0;
  opacity: 0.7;
}

.sakura-1 {
  top: 10%;
  left: 5%;
  animation: sway 5s infinite ease-in-out;
}

.sakura-2 {
  top: 20%;
  right: 10%;
  animation: sway 4s infinite ease-in-out reverse;
}

.sakura-3 {
  bottom: 30%;
  left: 15%;
  animation: sway 6s infinite ease-in-out;
}

.sakura-4 {
  bottom: 20%;
  right: 20%;
  animation: sway 5s infinite ease-in-out reverse;
}

.sakura-5 {
  top: 30%;
  left: 25%;
  animation: sway 7s infinite ease-in-out;
}

.sakura-6 {
  top: 15%;
  right: 25%;
  animation: sway 4s infinite ease-in-out reverse;
}

.sakura-7 {
  bottom: 25%;
  left: 10%;
  animation: sway 6s infinite ease-in-out;
}

.sakura-8 {
  bottom: 15%;
  right: 15%;
  animation: sway 5s infinite ease-in-out reverse;
}

.sakura-9 {
  top: 5%;
  left: 1%;
  animation: sway 6s infinite ease-in-out reverse;
}

.sakura-10 {
  top: 8%;
  right: 2%;
  animation: sway 5s infinite ease-in-out;
}

.sakura-11 {
  bottom: 10%;
  left: 3%;
  animation: sway 7s infinite ease-in-out;
}

.sakura-12 {
  bottom: 5%;
  right: 1%;
  animation: sway 4s infinite ease-in-out reverse;
}

@keyframes sway {
  0%, 100% {
    transform: translate(0, 0) rotate(0deg);
  }
  25% {
    transform: translate(5px, 5px) rotate(5deg);
  }
  50% {
    transform: translate(10px, 0) rotate(0deg);
  }
  75% {
    transform: translate(5px, -5px) rotate(-5deg);
  }
}

/* 飘落的樱花 */
.sakura-falling {
  position: fixed;
  font-size: 20px;
  z-index: 0;
  opacity: 0.6;
  animation: falling linear infinite;
}

.sakura-falling-1 {
  left: 10%;
  animation-duration: 10s;
  animation-delay: 0s;
}

.sakura-falling-2 {
  left: 30%;
  animation-duration: 12s;
  animation-delay: 2s;
}

.sakura-falling-3 {
  left: 60%;
  animation-duration: 8s;
  animation-delay: 4s;
}

.sakura-falling-4 {
  left: 80%;
  animation-duration: 15s;
  animation-delay: 1s;
}

.sakura-falling-5 {
  left: 5%;
  animation-duration: 11s;
  animation-delay: 3s;
}

.sakura-falling-6 {
  left: 90%;
  animation-duration: 13s;
  animation-delay: 0s;
}

@keyframes falling {
  0% {
    transform: translateY(-50px) rotate(0deg);
  }
  100% {
    transform: translateY(100vh) rotate(360deg);
  }
}

@keyframes gradientBG {
  0% {
    background-position: 0% 50%;
  }
  50% {
    background-position: 100% 50%;
  }
  100% {
    background-position: 0% 50%;
  }
}

.page-wrapper {
  display: flex;
  min-height: 100vh;
  position: relative;
  z-index: 1;
}

.side-background {
  flex: 1;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0.8;
}

.left-side {
  justify-content: flex-end;
}

.right-side {
  justify-content: flex-start;
}

.main-content {
  flex: 3; /* 中间内容区域占比3 */
  padding: 20px;
  background: linear-gradient(135deg, #fff5f5, #fdf2f2, #fdf4f4);
  background-size: 400% 400%;
  animation: gradientBG 15s ease infinite;
  border-radius: 20px;
  margin: 20px 0;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.15);
  border: 1px solid rgba(255, 188, 198, 0.3);
  position: relative;
  overflow: hidden;
  max-width: 1200px; /* 设置最大宽度 */
}

.main-content::before {
  content: "";
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(255, 255, 255, 0.8);
  z-index: -1;
}

/* 在主内容区域添加樱花装饰元素 */
.sakura-main {
  position: absolute;
  font-size: 24px;
  z-index: 0;
  opacity: 0.5;
  animation: sway 5s infinite ease-in-out;
}

.sakura-main-1 {
  top: 5%;
  left: 5%;
  animation: sway 6s infinite ease-in-out reverse;
}

.sakura-main-2 {
  top: 10%;
  right: 8%;
  animation: sway 5s infinite ease-in-out;
}

.sakura-main-3 {
  bottom: 15%;
  left: 10%;
  animation: sway 7s infinite ease-in-out;
}

.sakura-main-4 {
  bottom: 8%;
  right: 5%;
  animation: sway 4s infinite ease-in-out reverse;
}

.page-header {
  margin-bottom: 20px;
  position: relative;
  z-index: 1;
}

.custom-header :deep(.el-page-header__content) {
  font-weight: 600;
  color: #ff7bac;
  font-size: 18px;
}

.header-title {
  text-align: center;
  margin-bottom: 30px;
  position: relative;
  z-index: 1;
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
    transform: translateY(-10px);
  }
}

.main-title {
  font-size: 32px;
  color: #ff7bac;
  margin: 0 0 10px;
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

.toolbar {
  display: flex;
  justify-content: center;
  margin-bottom: 30px;
  position: relative;
  z-index: 1;
}

.custom-search :deep(.el-input__wrapper) {
  border-radius: 30px;
  box-shadow: 0 0 0 2px #ffb6c1 inset;
  background-color: rgba(255, 255, 255, 0.8);
  transition: all 0.3s ease;
}

.custom-search :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 3px #ff7bac inset;
}

.custom-search :deep(.el-input-group__prepend) {
  border-radius: 30px 0 0 30px;
  background-color: #ffcdd2;
  border: none;
}

.custom-search :deep(.el-input-group__append) {
  border-radius: 0 30px 30px 0;
  border: none;
}

.search-button {
  background: linear-gradient(135deg, #ff9ec0, #ff7bac);
  border: none;
  color: white;
  font-weight: 600;
}

.search-input {
  width: 50%;
  max-width: 600px;
}

.paper-list-vertical {
  width: 100%;
  position: relative;
  z-index: 1;
}

.list-content {
  display: flex;
  flex-direction: column;
  gap: 25px;
}

.paper-item {
  display: flex;
  align-items: center;
  background: rgba(255, 255, 255, 0.9);
  padding: 25px 30px;
  border-radius: 20px;
  border: 2px solid #ffcdd2;
  transition: all 0.3s ease;
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.1);
  position: relative;
  overflow: hidden;
}

.paper-item::before {
  content: "";
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 6px;
  background: linear-gradient(to right, #ffccd5, #ffb6c1, #ff9ec0);
}

.paper-item:hover {
  transform: translateY(-5px);
  box-shadow: 0 12px 30px rgba(0, 0, 0, 0.15);
  border-color: #ff7bac;
}

.paper-item::after {
  content: "🌸";
  position: absolute;
  top: 10px;
  right: 10px;
  font-size: 18px;
  opacity: 0.3;
  transform: rotate(20deg);
}

.paper-emoji {
  font-size: 36px;
  margin-right: 20px;
  filter: drop-shadow(2px 2px 2px rgba(0,0,0,0.1));
}

.paper-info {
  flex-grow: 1;
}

.paper-name {
  margin: 0 0 12px;
  font-size: 24px;
  color: #ff7bac;
  font-weight: 700;
}

.paper-description {
  margin: 0 0 20px;
  color: #666;
  font-size: 16px;
  min-height: 24px;
  line-height: 1.6;
  padding-left: 10px;
  border-left: 3px solid #ffb6c1;
}

.paper-meta {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 15px;
}

.meta-item {
  display: flex;
  align-items: center;
  background: rgba(255, 255, 255, 0.7);
  border-radius: 12px;
  padding: 12px;
  box-shadow: 0 3px 8px rgba(0, 0, 0, 0.05);
  transition: all 0.3s ease;
  border: 1px solid #ffebee;
}

.meta-item:hover {
  transform: translateY(-3px);
  box-shadow: 0 5px 15px rgba(0, 0, 0, 0.1);
  background: rgba(255, 255, 255, 1);
}

.meta-icon {
  font-size: 24px;
  margin-right: 10px;
  filter: drop-shadow(2px 2px 2px rgba(0,0,0,0.1));
}

.meta-text {
  display: flex;
  flex-direction: column;
}

.meta-label {
  font-size: 13px;
  color: #999;
  margin-bottom: 3px;
  font-weight: 500;
}

.meta-value {
  font-size: 16px;
  font-weight: 700;
  color: #ff7bac;
}

.paper-actions {
  flex-shrink: 0;
  margin-left: 30px;
}

.start-button {
  border-radius: 16px;
  background: linear-gradient(135deg, #ff9ec0, #ff7bac, #f8bbd0);
  border: none;
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 1px;
  height: 50px;
  transition: all 0.4s ease;
  box-shadow: 0 5px 15px rgba(255, 123, 172, 0.4);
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
  transform: translateY(-3px);
  box-shadow: 0 8px 20px rgba(255, 123, 172, 0.6);
}

.start-button:hover::before {
  left: 100%;
}

.start-button:active {
  transform: translateY(0);
}

.empty-state {
  text-align: center;
  padding: 50px 0;
  background: rgba(255, 255, 255, 0.8);
  border-radius: 20px;
  position: relative;
}

.empty-emoji {
  font-size: 64px;
  margin-top: 20px;
  animation: sadFloat 3s infinite;
}

@keyframes sadFloat {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-15px);
  }
}

/* 响应式设计 */
@media (max-width: 768px) {
  .page-wrapper {
    flex-direction: column;
  }
  
  .side-background {
    display: none;
  }
  
  .main-content {
    width: 100%;
    flex: 1;
    max-width: none;
  }
  
  /* 在移动端也显示樱花装饰 */
  .sakura-main {
    position: absolute;
    font-size: 20px;
    z-index: 0;
    opacity: 0.4;
  }
  
  .main-title {
    font-size: 26px;
  }
  
  .subtitle {
    font-size: 16px;
  }
  
  .paper-item {
    flex-direction: column;
    text-align: center;
  }
  
  .paper-emoji {
    margin-right: 0;
    margin-bottom: 15px;
  }
  
  .paper-actions {
    margin-left: 0;
    margin-top: 20px;
  }
  
  .paper-meta {
    grid-template-columns: 1fr;
  }
  
  .meta-item {
    justify-content: center;
  }
  
  .search-input {
    width: 100%;
  }
  
  .sakura,
  .sakura-falling {
    display: block; /* 确保在移动端显示樱花元素 */
  }
}
</style>