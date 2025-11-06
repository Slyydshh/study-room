<template>
  <div class="exam-ranking-wrapper">
    <div class="exam-ranking-container">
      <!-- 页面标题 -->
      <div class="page-header">
        <h1 class="main-title">
          <span class="emoji">🏆</span>
          考试排行榜
          <span class="emoji">🏆</span>
        </h1>
        <p class="subtitle">查看考试排名情况，挑战更高的分数</p>
        <div class="cute-decoration">
          <span class="cute-element"></span>
          <span class="cute-element">📚</span>
          <span class="cute-element">✏️</span>
          <span class="cute-element">💯</span>
          <span class="cute-element">✨</span>
        </div>
      </div>

      <!-- 筛选面板 -->
      <el-card class="filter-card" shadow="hover">
        <template #header>
          <div class="filter-header">
            <h3><span class="filter-icon">🔍</span> 筛选条件</h3>
          </div>
        </template>
        <div class="filter-controls">
          <div class="filter-item">
            <label class="filter-label">试卷选择</label>
            <el-select 
              v-model="selectedPaperId" 
              placeholder="选择试卷" 
              clearable 
              class="filter-select"
              @change="loadRanking"
            >
              <el-option 
                v-for="paper in paperList" 
                :key="paper.id" 
                :label="paper.name" 
                :value="paper.id" 
              />
            </el-select>
          </div>
          
          <div class="filter-item">
            <label class="filter-label">显示数量</label>
            <el-select 
              v-model="rankingLimit" 
              placeholder="显示数量" 
              class="filter-select"
              @change="loadRanking"
            >
              <el-option label="前10名" :value="10" />
              <el-option label="前20名" :value="20" />
              <el-option label="前50名" :value="50" />
              <el-option label="前100名" :value="100" />
            </el-select>
          </div>
          
          <div class="filter-item">
            <label class="filter-label">操作</label>
            <el-button 
              type="primary" 
              @click="loadRanking" 
              :loading="loading"
              class="refresh-btn"
            >
              <el-icon><Refresh /></el-icon>
              刷新数据
            </el-button>
          </div>
        </div>
      </el-card>

      <!-- 冠军展示区和统计信息 -->
      <div class="champion-stats-container">
        <!-- 冠军展示区 -->
        <div v-if="rankingList.length > 0 && rankingList[0]" class="champion-card">
          <div class="champion-badge">👑 榜首</div>
          <div class="champion-content">
            <div class="champion-avatar">
              <el-avatar :size="48" class="avatar">{{ rankingList[0].studentName.charAt(0) }}</el-avatar>
              <div class="cute-crown">👑</div>
            </div>
            <div class="champion-details">
              <div class="champion-name">{{ rankingList[0].studentName }}</div>
              <div class="champion-score">{{ rankingList[0].score }}分</div>
              <div class="champion-paper">{{ rankingList[0].paper?.name }}</div>
            </div>
          </div>
          <div class="cute-motivation">
            <span class="sparkle">✨</span>
            太棒了！继续保持哦！
            <span class="sparkle">✨</span>
          </div>
        </div>

        <!-- 统计信息 -->
        <el-card class="stats-card" shadow="hover">
          <template #header>
            <div class="stats-header">
              <el-icon class="section-icon"><DataAnalysis /></el-icon>
              <span>{{ statsTitle }}</span>
            </div>
          </template>
          
          <div class="stats-grid">
            <div class="stat-item">
              <div class="stat-icon primary">👥</div>
              <div class="stat-content">
                <div class="stat-value">{{ totalParticipants }}</div>
                <div class="stat-label">参与人数</div>
              </div>
            </div>
            
            <div class="stat-item">
              <div class="stat-icon success">📊</div>
              <div class="stat-content">
                <div class="stat-value">{{ averageScore }}</div>
                <div class="stat-label">平均分</div>
              </div>
            </div>
            
            <div class="stat-item">
              <div class="stat-icon warning">🎯</div>
              <div class="stat-content">
                <div class="stat-value">{{ maxScore }}</div>
                <div class="stat-label">最高分</div>
              </div>
            </div>
            
            <div class="stat-item">
              <div class="stat-icon danger">📉</div>
              <div class="stat-content">
                <div class="stat-value">{{ minScore }}</div>
                <div class="stat-label">最低分</div>
              </div>
            </div>
          </div>
        </el-card>
      </div>

      <!-- 排行榜表格 -->
      <el-card class="ranking-card" shadow="hover">
        <template #header>
          <div class="ranking-header">
            <el-icon class="section-icon"><Medal /></el-icon>
            <span>排行榜详情</span>
          </div>
        </template>
        
        <div v-if="loading" class="loading-container">
          <el-skeleton :rows="10" animated />
        </div>
        
        <div v-else-if="rankingList.length > 0" class="ranking-table-container">
          <el-table 
            :data="rankingList" 
            stripe 
            style="width: 100%"
            class="ranking-table"
            :show-header="true"
          >
            <el-table-column prop="rank" label="排名" width="80" align="center">
              <template #default="scope">
                <div class="rank-cell" :class="getRankClass(scope.$index + 1)">
                  <span v-if="scope.$index === 0" class="medal">🥇</span>
                  <span v-else-if="scope.$index === 1" class="medal">🥈</span>
                  <span v-else-if="scope.$index === 2" class="medal">🥉</span>
                  <span v-else>{{ scope.$index + 1 }}</span>
                </div>
              </template>
            </el-table-column>
            
            <el-table-column prop="studentName" label="考生姓名" min-width="120">
              <template #default="scope">
                <div class="student-cell">
                  <el-avatar :size="32" class="student-avatar">{{ scope.row.studentName.charAt(0) }}</el-avatar>
                  <span class="student-name">{{ scope.row.studentName }}</span>
                </div>
              </template>
            </el-table-column>
            
            <el-table-column prop="paper.name" label="试卷名称" min-width="150" show-overflow-tooltip />
            
            <el-table-column prop="score" label="得分" align="center" width="100">
              <template #default="scope">
                <span class="score-text">{{ scope.row.score }}</span>
                <div class="score-detail">
                  / {{ scope.row.paper?.totalScore }}
                </div>
              </template>
            </el-table-column>
            
            <el-table-column label="正确率" align="center" width="100">
              <template #default="scope">
                <el-tag :type="getPercentageTagType(calculatePercentage(scope.row.score, scope.row.paper?.totalScore))" class="percentage-tag">
                  {{ calculatePercentage(scope.row.score, scope.row.paper?.totalScore) }}%
                </el-tag>
              </template>
            </el-table-column>
            
            <el-table-column prop="endTime" label="考试时间" align="center" width="180">
              <template #default="scope">
                {{ formatDateTime(scope.row.endTime) }}
              </template>
            </el-table-column>
          </el-table>
        </div>
        
        <div v-else class="empty-state">
          <div class="empty-icon">📭</div>
          <div class="empty-text">暂无排行榜数据</div>
          <div class="empty-hint">快去参加考试，成为第一个上榜的人吧！</div>
          <div class="cute-motivation-text">💪 加油，你一定可以的！</div>
        </div>
      </el-card>

      <!-- 操作按钮 -->
      <div class="action-buttons">
        <el-button @click="goToHome">
          <el-icon><HomeFilled /></el-icon>
          返回首页
        </el-button>
        <el-button type="primary" @click="goToExamList">
          <el-icon><Refresh /></el-icon>
          再考一次
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh, HomeFilled, Trophy, Filter, DataAnalysis, Medal } from '@element-plus/icons-vue'
import request from '../utils/request'

const router = useRouter()

// 响应式数据
const loading = ref(false)
const rankingList = ref([])
const paperList = ref([])
const selectedPaperId = ref(null)
const rankingLimit = ref(10)
const allRecords = ref([]) // 用于统计的所有考试记录

// 计算属性 - 基于所有记录进行统计
const averageScore = computed(() => {
  if (allRecords.value.length === 0) return 0
  const total = allRecords.value.reduce((sum, record) => sum + Number(record.score), 0)
  return (total / allRecords.value.length).toFixed(1)
})

const maxScore = computed(() => {
  if (allRecords.value.length === 0) return 0
  return Math.max(...allRecords.value.map(record => Number(record.score)))
})

const minScore = computed(() => {
  if (allRecords.value.length === 0) return 0
  return Math.min(...allRecords.value.map(record => Number(record.score)))
})

const totalParticipants = computed(() => {
  return allRecords.value.length
})

// 动态统计标题
const statsTitle = computed(() => {
  if (selectedPaperId.value) {
    const selectedPaper = paperList.value.find(p => p.id === selectedPaperId.value)
    return `${selectedPaper?.name || '选中试卷'} 统计`
  }
  return '全部试卷统计'
})

// 获取试卷列表
const getPaperList = async () => {
  try {
    // 调用后端试卷列表API，只传递状态筛选参数
    const res = await request.get('/api/papers/list', {
      params: {
        status: 'PUBLISHED'  // 只获取已发布的试卷
      }
    })
    // 修正数据解析：后端返回的数据直接在res.data中，不是res.data.records
    paperList.value = res.data || []
    console.log('试卷列表加载成功，共', paperList.value.length, '个试卷')
  } catch (error) {
    console.error('获取试卷列表失败：', error)
    ElMessage.error('获取试卷列表失败')
  }
}

// 加载排行榜数据
const loadRanking = async () => {
  loading.value = true
  try {
    // 修正API调用参数，使用后端支持的paperId和limit参数
    const displayParams = {
      paperId: selectedPaperId.value,   // 试卷ID筛选参数
      limit: rankingLimit.value        // 显示数量限制参数
    }
    
    const statsParams = {
      paperId: selectedPaperId.value,   // 试卷ID筛选参数  
      limit: 1000                      // 统计时获取所有记录
    }
    
    // 并行调用两个API：一个用于显示，一个用于统计
    const [rankingRes, statsRes] = await Promise.all([
      request.get('/api/exam-records/ranking', { params: displayParams }),
      request.get('/api/exam-records/ranking', { params: statsParams })
    ])
    
    // 设置排行榜数据和统计数据
    rankingList.value = rankingRes.data || []
    allRecords.value = statsRes.data || []
  } catch (error) {
    console.error('获取排行榜数据失败：', error)
    ElMessage.error('获取排行榜数据失败')
  } finally {
    loading.value = false
  }
}

// 获取排名样式类
const getRankClass = (rank) => {
  if (rank === 1) return 'rank-first'
  if (rank === 2) return 'rank-second'
  if (rank === 3) return 'rank-third'
  return 'rank-normal'
}

// 计算百分比
const calculatePercentage = (score, totalScore) => {
  if (!score || !totalScore) return 0
  return ((score / totalScore) * 100).toFixed(1)
}

// 获取百分比标签类型
const getPercentageTagType = (percentage) => {
  const percent = parseFloat(percentage);
  if (percent >= 90) return 'success';
  if (percent >= 80) return 'warning';
  if (percent >= 60) return '';
  return 'danger';
}

// 格式化日期时间
const formatDateTime = (dateTime) => {
  if (!dateTime) return '-'
  return new Date(dateTime).toLocaleString('zh-CN')
}

// 导航函数
const goToHome = () => {
  router.push('/home')
}

const goToExamList = () => {
  router.push('/exam/list')
}

onMounted(() => {
  getPaperList()
  loadRanking()
})
</script>

<style scoped>
.exam-ranking-wrapper {
  background: linear-gradient(135deg, #f5d4d9, #ffc3a0);
  min-height: 100vh;
  padding: 20px;
}

.exam-ranking-container {
  max-width: 1200px;
  margin: 0 auto;
}

/* 页面标题 */
.page-header {
  text-align: center;
  margin-bottom: 30px;
  color: #6b4a5a;
  padding: 20px 0;
  background: linear-gradient(135deg, #ffb6c1, #ff6b9c);
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
  position: relative;
  overflow: hidden;
}

.main-title {
  font-size: 2.5rem;
  font-weight: 700;
  margin-bottom: 10px;
  color: #6b4a5a;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 15px;
}

.emoji {
  font-size: 2rem;
  animation: bounce 2s infinite;
}

.emoji:nth-child(1) {
  animation-delay: 0s;
}

.emoji:nth-child(3) {
  animation-delay: 0.5s;
}

.subtitle {
  font-size: 1.1rem;
  color: #6b4a5a;
  margin: 0 0 15px;
}

.cute-decoration {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-top: 10px;
}

.cute-element {
  font-size: 1.2rem;
  animation: float 3s ease-in-out infinite;
}

.cute-element:nth-child(1) {
  animation-delay: 0s;
}

.cute-element:nth-child(2) {
  animation-delay: 0.5s;
}

.cute-element:nth-child(3) {
  animation-delay: 1s;
}

.cute-element:nth-child(4) {
  animation-delay: 1.5s;
}

.cute-element:nth-child(5) {
  animation-delay: 2s;
}

/* 筛选面板 */
.filter-card {
  margin-bottom: 20px;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  border: none;
  background: rgba(255, 255, 255, 0.85);
}

.filter-card :deep(.el-card__header) {
  background: linear-gradient(to right, #ffafbd, #ffc3a0);
  border-bottom: 1px solid #e9ecef;
  padding: 20px;
  border-radius: 12px 12px 0 0 !important;
}

.filter-header h3 {
  margin: 0;
  color: #6b4a5a;
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 1.3rem;
  font-weight: 600;
}

.filter-icon {
  font-size: 1.4rem;
}

.filter-controls {
  display: flex;
  gap: 30px;
  padding: 25px;
  flex-wrap: wrap;
  align-items: end;
  background: white;
  border-radius: 0 0 12px 12px;
}

.filter-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 200px;
}

.filter-label {
  font-weight: 500;
  color: #6b4a5a;
  font-size: 0.95rem;
}

.filter-select {
  width: 100%;
}

.filter-item:last-child {
  justify-content: flex-end;
}

.refresh-btn {
  height: 30px;
  padding: 0 24px;
  font-weight: 500;
  background: linear-gradient(135deg, #ffa2c1, #fde1e5);
  border: none;
  color: #6b4a5a;
}

.refresh-btn:hover {
  background: linear-gradient(135deg, #fde1e5, #ffa2c1);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(255, 107, 156, 0.3);
  transition: all 0.3s ease;
}

/* 冠军展示区和统计信息容器 */
.champion-stats-container {
  display: flex;
  gap: 20px;
  margin-bottom: 20px;
}

/* 冠军卡片 */
.champion-card {
  background: linear-gradient(135deg, #fff9e6, #ffc3a0);
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
  border: 1px solid #ffb6c1;
  flex: 1;
  min-width: 250px;
  position: relative;
  overflow: hidden;
}

.champion-badge {
  position: absolute;
  top: 10px;
  right: -30px;
  background: #ff6b9c;
  color: #fff;
  padding: 4px 30px;
  font-size: 0.8rem;
  font-weight: bold;
  transform: rotate(30deg);
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.1);
}

.champion-content {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-top: 20px;
  margin-bottom: 15px;
}

.champion-avatar {
  position: relative;
}

.avatar {
  background: linear-gradient(135deg, #ffafbd, #ff6b9c);
  font-size: 1.2rem;
  font-weight: bold;
  color: #fff;
  width: 48px;
  height: 48px;
  line-height: 48px;
  border: 2px solid #fff;
}

.cute-crown {
  position: absolute;
  top: -10px;
  left: 50%;
  transform: translateX(-50%);
  font-size: 1.5rem;
  animation: bounce 2s infinite;
}

.champion-details {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.champion-name {
  font-size: 1.3rem;
  font-weight: 700;
  color: #6b4a5a;
}

.champion-score {
  font-size: 1.5rem;
  font-weight: 800;
  color: #ff6b9c;
}

.champion-paper {
  font-size: 0.9rem;
  color: #6b4a5a;
  font-weight: 500;
}

.cute-motivation {
  text-align: center;
  font-size: 0.9rem;
  color: #6b4a5a;
  background: rgba(255, 255, 255, 0.7);
  padding: 8px;
  border-radius: 6px;
  font-weight: 500;
}

.sparkle {
  animation: sparkle 1.5s infinite;
}

.sparkle:nth-child(1) {
  animation-delay: 0s;
}

.sparkle:nth-child(3) {
  animation-delay: 0.75s;
}

/* 统计卡片 */
.stats-card {
  flex: 2;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
  min-width: 300px;
  border: none;
  background: rgba(255, 255, 255, 0.85);
}

.stats-header {
  font-size: 1.2rem;
  font-weight: 600;
  color: #6b4a5a;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.stat-item {
  display: flex;
  gap: 15px;
  padding: 15px;
  border-radius: 8px;
  background: #fff9f9;
  border: 1px solid #ffb6c1;
  transition: all 0.3s ease;
}

.stat-item:hover {
  transform: translateY(-3px);
  box-shadow: 0 4px 8px rgba(255, 107, 156, 0.2);
  background: #fff;
}

.stat-icon {
  font-size: 1.5rem;
  width: 50px;
  height: 50px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  flex-shrink: 0;
}

.stat-icon.primary {
  background: linear-gradient(135deg, #ffafbd, #ff6b9c);
  color: white;
}

.stat-icon.success {
  background: linear-gradient(135deg, #48bb78, #38a169);
  color: white;
}

.stat-icon.warning {
  background: linear-gradient(135deg, #ffb6c1, #ff6b9c);
  color: white;
}

.stat-icon.danger {
  background: linear-gradient(135deg, #f56565, #ff6b9c);
  color: white;
}

.stat-content {
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.stat-value {
  font-size: 1.8rem;
  font-weight: 700;
  color: #6b4a5a;
}

.stat-label {
  font-size: 0.9rem;
  color: #6b4a5a;
  margin-top: 5px;
}

/* 排行榜卡片 */
.ranking-card {
  margin-bottom: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
  border: none;
  background: rgba(255, 255, 255, 0.85);
}

.ranking-header {
  font-size: 1.2rem;
  font-weight: 600;
  color: #6b4a5a;
  display: flex;
  align-items: center;
  gap: 10px;
}

.ranking-table-container {
  padding: 10px 0;
}

.ranking-table :deep(.el-table__row:hover) {
  background-color: #fff9f9;
}

.rank-cell {
  font-weight: bold;
  font-size: 1.1rem;
}

.rank-first {
  color: #ff6b9c;
  font-weight: bold;
}

.rank-second {
  color: #ffb6c1;
  font-weight: bold;
}

.rank-third {
  color: #ffafbd;
  font-weight: bold;
}

.medal {
  font-size: 1.2rem;
}

.student-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.student-avatar {
  background: linear-gradient(135deg, #ffafbd, #ff6b9c);
  color: white;
  font-weight: bold;
}

.student-name {
  font-weight: 500;
}

.score-text {
  font-size: 1.2rem;
  font-weight: 700;
  color: #6b4a5a;
}

.score-detail {
  font-size: 0.85rem;
  color: #6b4a5a;
}

.percentage-tag {
  font-weight: bold;
}

/* 空状态 */
.empty-state {
  text-align: center;
  padding: 60px 20px;
}

.empty-icon {
  font-size: 4rem;
  margin-bottom: 20px;
  opacity: 0.5;
}

.empty-text {
  font-size: 1.5rem;
  font-weight: 600;
  color: #6b4a5a;
  margin-bottom: 10px;
}

.empty-hint {
  color: #6b4a5a;
}

.cute-motivation-text {
  margin-top: 20px;
  font-size: 1.1rem;
  color: #ff6b9c;
  font-weight: 500;
}

/* 操作按钮 */
.action-buttons {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-top: 20px;
}

.action-buttons .el-button {
  padding: 12px 24px;
  font-size: 1rem;
  border-radius: 6px;
  min-width: 120px;
  background: linear-gradient(135deg, #fff, #fff9f9);
  border: 1px solid #ffb6c1;
  color: #6b4a5a;
}

.action-buttons .el-button:hover {
  background: linear-gradient(135deg, #fff9f9, #ffb6c1);
  border: 1px solid #ff6b9c;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(255, 107, 156, 0.2);
  transition: all 0.3s ease;
}

.action-buttons .el-button--primary {
  background: linear-gradient(135deg, #ff6b9c, #ffb6c1);
  border: none;
  color: #fff;
}

.action-buttons .el-button--primary:hover {
  background: linear-gradient(135deg, #ffb6c1, #ff6b9c);
  box-shadow: 0 4px 12px rgba(255, 107, 156, 0.3);
}

/* 动画 */
@keyframes bounce {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-5px); }
}

@keyframes sparkle {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.3; }
}

/* 响应式设计 */
@media (max-width: 992px) {
  .champion-stats-container {
    flex-direction: column;
  }
  
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .filter-controls {
    gap: 15px;
  }
}

@media (max-width: 768px) {
  .exam-ranking-wrapper {
    padding: 15px;
  }
  
  .main-title {
    font-size: 2rem;
  }
  
  .filter-controls {
    flex-direction: column;
    align-items: stretch;
    padding: 20px;
    gap: 20px;
  }
  
  .filter-item {
    min-width: auto;
  }
  
  .filter-item:last-child {
    align-items: center;
  }
  
  .filter-select {
    width: 100%;
  }
  
  .stats-grid {
    grid-template-columns: 1fr 1fr;
    gap: 15px;
  }
  
  .champion-card {
    padding: 15px;
  }
  
  .champion-content {
    gap: 12px;
  }
  
  .champion-name {
    font-size: 1.1rem;
  }
  
  .champion-score {
    font-size: 1.2rem;
  }
  
  :deep(.ranking-table .el-table__cell) {
    padding: 8px 0;
  }
  
  .student-cell {
    flex-direction: column;
    gap: 5px;
    text-align: center;
  }
  
  .action-buttons {
    flex-direction: column;
    gap: 10px;
    align-items: center;
  }
  
  .action-buttons .el-button {
    width: 100%;
    max-width: 300px;
  }
}

@media (max-width: 576px) {
  .exam-ranking-wrapper {
    padding: 10px;
  }
  
  .exam-ranking-container {
    padding: 0;
  }
  
  .page-header {
    margin-bottom: 20px;
    padding: 15px;
  }
  
  .main-title {
    font-size: 1.8rem;
  }
  
  .subtitle {
    font-size: 1rem;
  }
  
  .filter-card {
    margin-bottom: 20px;
  }
  
  .filter-card :deep(.el-card__header) {
    padding: 12px 15px;
  }
  
  .filter-header h3 {
    font-size: 1.1rem;
  }
  
  .filter-controls {
    padding: 12px;
    margin-top: 15px;
  }
  
  .champion-card {
    padding: 12px;
  }
  
  .champion-badge {
    right: -35px;
    padding: 3px 25px;
    font-size: 0.7rem;
  }
  
  .champion-content {
    gap: 10px;
    margin-top: 15px;
  }
  
  .avatar {
    width: 40px;
    height: 40px;
    line-height: 40px;
  }
  
  .champion-name {
    font-size: 1rem;
  }
  
  .champion-score {
    font-size: 1.1rem;
  }
  
  .champion-paper {
    font-size: 0.8rem;
  }
  
  .stats-grid {
    grid-template-columns: 1fr;
    gap: 15px;
  }
  
  .stat-item {
    padding: 12px;
  }
  
  .stat-icon {
    width: 50px;
    height: 50px;
    font-size: 1.5rem;
  }
  
  .stat-value {
    font-size: 1.5rem;
  }
  
  .stat-label {
    font-size: 0.8rem;
  }
  
  :deep(.ranking-table .el-table__cell) {
    padding: 5px 0;
  }
  
  :deep(.el-table) {
    font-size: 0.9rem;
  }
  
  :deep(.el-table th) {
    padding: 5px 0;
  }
}

@media (max-width: 400px) {
  .exam-ranking-wrapper {
    padding: 5px;
  }
  
  .exam-ranking-container {
    padding: 0;
  }
  
  .main-title {
    font-size: 1.5rem;
  }
  
  .champion-content {
    gap: 8px;
  }
  
  .avatar {
    width: 36px;
    height: 36px;
    line-height: 36px;
  }
  
  .champion-details {
    gap: 3px;
  }
  
  .champion-name {
    font-size: 0.95rem;
  }
  
  .champion-score {
    font-size: 1rem;
  }
  
  .champion-paper {
    font-size: 0.75rem;
  }
  
  .stats-grid {
    gap: 10px;
  }
  
  .stat-item {
    padding: 10px;
  }
  
  .stat-icon {
    width: 40px;
    height: 40px;
    font-size: 1.2rem;
  }
  
  .stat-content {
    gap: 2px;
  }
  
  .stat-value {
    font-size: 1.2rem;
  }
  
  .stat-label {
    font-size: 0.7rem;
  }
  
  :deep(.el-table th),
  :deep(.el-table td) {
    padding: 3px 0;
  }
  
  :deep(.el-table) {
    font-size: 0.8rem;
  }
  
  .filter-card :deep(.el-card__header) {
    padding: 15px;
  }
  
  .filter-header h3 {
    font-size: 1.2rem;
  }
  
  .filter-controls {
    padding: 15px;
    gap: 15px;
  }
  
  .filter-item {
    gap: 6px;
  }
  
  .action-buttons .el-button {
    font-size: 0.9rem;
    padding: 10px 15px;
    max-width: 100%;
  }
}
</style>