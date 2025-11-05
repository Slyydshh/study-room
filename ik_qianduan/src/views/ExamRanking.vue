<template>
  <div class="exam-ranking-wrapper">
    <div class="exam-ranking-container">
      <!-- 页面标题 -->
      <div class="page-header">
        <h1 class="main-title">
          <span class="title-icon">🏆</span>
          考试排行榜
          <span class="title-icon">🏆</span>
        </h1>
        <p class="subtitle">挑战极限，追求卓越！看看谁是真正的学霸之王？</p>
        
        <!-- 添加操作按钮 -->
        <div class="action-buttons">
          <el-button 
            type="primary" 
            @click="goToHome"
            size="large"
            icon="HomeFilled"
          >
            返回首页
          </el-button>
          <el-button 
            type="success" 
            @click="goToExamList"
            size="large"
            icon="Refresh"
          >
            再考一次
          </el-button>
        </div>
      </div>

      <!-- 筛选面板 -->
      <el-card class="filter-card">
        <div class="filter-header">
          <h3>筛选条件</h3>
        </div>
        <div class="filter-controls">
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
          
          <el-button 
            type="primary" 
            @click="loadRanking" 
            :loading="loading"
            class="refresh-btn"
          >
            <el-icon><Refresh /></el-icon>
            刷新
          </el-button>
        </div>
      </el-card>

      <!-- 主要内容区域 -->
      <div class="content-area">
        <!-- 排行榜列表 -->
        <div class="ranking-section">
          <!-- 冠军展示区 -->
          <div v-if="rankingList.length > 0 && rankingList[0]" class="champion-card">
            <div class="crown-icon">👑</div>
            <div class="champion-content">
              <div class="champion-avatar">
                <el-avatar :size="80" class="avatar">{{ rankingList[0].studentName.charAt(0) }}</el-avatar>
              </div>
              <div class="champion-details">
                <div class="champion-name">{{ rankingList[0].studentName }}</div>
                <div class="champion-score">{{ rankingList[0].score }}分</div>
                <div class="champion-paper">试卷：{{ rankingList[0].paper?.name }}</div>
                <div class="champion-badge">当前考试之王!</div>
              </div>
            </div>
          </div>

          <!-- 排行榜表格 -->
          <el-card class="ranking-card">
            <div v-if="loading" class="loading-container">
              <el-skeleton :rows="10" animated />
            </div>
            
            <div v-else-if="rankingList.length > 0" class="ranking-table-container">
              <el-table 
                :data="rankingList" 
                stripe 
                style="width: 100%"
                class="ranking-table"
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
                    <el-tag :type="getPercentageTagType(calculatePercentage(scope.row.score, scope.row.paper?.totalScore))">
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
            </div>
          </el-card>
        </div>

        <!-- 统计侧边栏 -->
        <div class="stats-section">
          <el-card class="stats-card">
            <template #header>
              <div class="stats-header">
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
          
          <!-- 激励语录 -->
          <el-card class="motivation-card">
            <div class="motivation-content">
              <div class="quote-icon">💬</div>
              <p class="motivation-text">每一次挑战都是成长的机会！加油冲刺更高的排名吧！</p>
              <div class="emojis">
                <span class="emoji">🌟</span>
                <span class="emoji">🚀</span>
                <span class="emoji">💎</span>
                <span class="emoji">🔥</span>
              </div>
            </div>
          </el-card>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh, HomeFilled } from '@element-plus/icons-vue'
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
  background: linear-gradient(135deg, #667eea 20%, #84a2ec 60%);
  min-height: 100vh;
  padding: 20px;
}

.exam-ranking-container {
  max-width: 1400px;
  margin: 0 auto;
}

/* 页面标题 */
.page-header {
  text-align: center;
  margin-bottom: 30px;
  color: white;
}

.main-title {
  font-size: 2.5rem;
  font-weight: 700;
  margin-bottom: 10px;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}

.title-icon {
  font-size: 1.8rem;
}

.subtitle {
  font-size: 1.1rem;
  opacity: 0.9;
  margin: 0 0 20px;
}

/* 操作按钮 */
.action-buttons {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-top: 20px;
}

.action-buttons .el-button {
  font-size: 1.1rem;
  padding: 15px 25px;
  border-radius: 8px;
  font-weight: 500;
}

/* 筛选面板 */
.filter-card {
  margin-bottom: 30px;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.filter-header h3 {
  margin: 0;
  color: #333;
}

.filter-controls {
  display: flex;
  gap: 20px;
  margin-top: 20px;
  flex-wrap: wrap;
  align-items: center;
}

.filter-select {
  width: 200px;
}

.refresh-btn {
  height: 40px;
}

/* 内容区域 */
.content-area {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 20px;
}

/* 排行榜部分 */
.ranking-section {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* 冠军卡片 */
.champion-card {
  background: linear-gradient(135deg, #ffd700, #ffed4e);
  border-radius: 16px;
  padding: 30px;
  text-align: center;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
  position: relative;
  overflow: hidden;
}

.crown-icon {
  position: absolute;
  top: 10px;
  right: 20px;
  font-size: 2rem;
  animation: pulse 2s infinite;
}

.champion-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 20px;
}

.champion-avatar {
  position: relative;
}

.avatar {
  background: linear-gradient(135deg, #ffb347, #ffcc33);
  font-size: 2rem;
  font-weight: bold;
  color: #8b6914;
}

.champion-details {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.champion-name {
  font-size: 1.8rem;
  font-weight: 800;
  color: #8b6914;
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.1);
}

.champion-score {
  font-size: 2.5rem;
  font-weight: 900;
  color: #b8860b;
}

.champion-paper {
  font-size: 1rem;
  color: #8b6914;
  font-weight: 500;
}

.champion-badge {
  background: rgba(255, 255, 255, 0.8);
  padding: 8px 20px;
  border-radius: 20px;
  font-weight: 600;
  color: #b8860b;
  display: inline-block;
  margin-top: 5px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.1);
}

/* 排行榜卡片 */
.ranking-card {
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.ranking-table-container {
  padding: 10px 0;
}

.ranking-table :deep(.el-table__row:hover) {
  background-color: #f5f7fa;
}

.rank-cell {
  font-weight: bold;
  font-size: 1.1rem;
}

.rank-first {
  color: #ff6b6b;
  font-size: 1.4rem;
}

.rank-second {
  color: #667eea;
  font-size: 1.3rem;
}

.rank-third {
  color: #48bb78;
  font-size: 1.2rem;
}

.medal {
  font-size: 1.5rem;
}

.student-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.student-avatar {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
  font-weight: bold;
}

.student-name {
  font-weight: 500;
}

.score-text {
  font-size: 1.2rem;
  font-weight: 700;
  color: #333;
}

.score-detail {
  font-size: 0.85rem;
  color: #666;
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
  color: #666;
  margin-bottom: 10px;
}

.empty-hint {
  color: #999;
}

/* 统计部分 */
.stats-section {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.stats-card {
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.stats-header {
  font-size: 1.2rem;
  font-weight: 600;
  color: #333;
  text-align: center;
}

.stats-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

.stat-item {
  display: flex;
  gap: 15px;
  padding: 15px;
  border-radius: 10px;
  background: #f8f9fa;
  transition: all 0.3s ease;
}

.stat-item:hover {
  transform: translateY(-3px);
  box-shadow: 0 4px 8px rgba(0, 0, 0, 0.1);
  background: #fff;
}

.stat-icon {
  font-size: 2rem;
  width: 60px;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  flex-shrink: 0;
}

.stat-icon.primary {
  background: linear-gradient(135deg, #4facfe, #00f2fe);
  color: white;
}

.stat-icon.success {
  background: linear-gradient(135deg, #48bb78, #38a169);
  color: white;
}

.stat-icon.warning {
  background: linear-gradient(135deg, #ff6b6b, #ffa500);
  color: white;
}

.stat-icon.danger {
  background: linear-gradient(135deg, #f56565, #e53e3e);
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
  color: #333;
}

.stat-label {
  font-size: 0.9rem;
  color: #666;
  margin-top: 5px;
}

/* 激励卡片 */
.motivation-card {
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.motivation-content {
  text-align: center;
  padding: 20px 0;
}

.quote-icon {
  font-size: 2rem;
  margin-bottom: 15px;
  color: #4facfe;
}

.motivation-text {
  font-size: 1.1rem;
  font-weight: 500;
  color: #333;
  margin-bottom: 20px;
  line-height: 1.6;
}

.emojis {
  display: flex;
  justify-content: center;
  gap: 20px;
}

.emoji {
  font-size: 1.8rem;
  animation: float 3s ease-in-out infinite;
}

.emoji:nth-child(2) {
  animation-delay: 0.5s;
}

.emoji:nth-child(3) {
  animation-delay: 1s;
}

.emoji:nth-child(4) {
  animation-delay: 1.5s;
}

/* 动画 */
@keyframes pulse {
  0% { transform: scale(1); }
  50% { transform: scale(1.1); }
  100% { transform: scale(1); }
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .content-area {
    grid-template-columns: 1fr;
  }
  
  .stats-section {
    flex-direction: row;
  }
  
  .motivation-card {
    flex: 1;
  }
}

@media (max-width: 992px) {
  .content-area {
    gap: 15px;
  }
  
  .stats-grid {
    grid-template-columns: 1fr 1fr;
  }
  
  .filter-controls {
    gap: 15px;
  }
  
  .stats-section {
    flex-direction: column;
  }
  
  .motivation-card {
    width: 100%;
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
  }
  
  .filter-select {
    width: 100%;
  }
  
  .stats-section {
    flex-direction: column;
  }
  
  .stats-grid {
    grid-template-columns: 1fr 1fr;
    gap: 15px;
  }
  
  .champion-card {
    padding: 20px;
  }
  
  .champion-name {
    font-size: 1.5rem;
  }
  
  .champion-score {
    font-size: 2rem;
  }
  
  :deep(.ranking-table .el-table__cell) {
    padding: 8px 0;
  }
  
  .student-cell {
    flex-direction: column;
    gap: 5px;
    text-align: center;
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
  }
  
  .main-title {
    font-size: 1.8rem;
  }
  
  .subtitle {
    font-size: 1rem;
  }
  
  .action-buttons {
    flex-direction: column;
    gap: 10px;
    align-items: center;
  }
  
  .action-buttons .el-button {
    width: 80%;
    font-size: 1rem;
    padding: 12px 20px;
  }
  
  .filter-card {
    margin-bottom: 20px;
  }
  
  .filter-controls {
    margin-top: 15px;
  }
  
  .content-area {
    gap: 10px;
    display: flex;
    flex-direction: column;
  }
  
  .champion-card {
    padding: 15px;
  }
  
  .crown-icon {
    font-size: 1.5rem;
    top: 5px;
    right: 10px;
  }
  
  .champion-name {
    font-size: 1.3rem;
  }
  
  .champion-score {
    font-size: 1.5rem;
  }
  
  .champion-badge {
    font-size: 0.9rem;
    padding: 5px 15px;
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
  
  .motivation-content {
    padding: 15px 0;
  }
  
  .motivation-text {
    font-size: 1rem;
    padding: 0 10px;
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
    gap: 10px;
  }
  
  .avatar {
    width: 60px;
    height: 60px;
    line-height: 60px;
    font-size: 1.5rem;
  }
  
  .champion-details {
    gap: 5px;
  }
  
  .champion-name {
    font-size: 1.2rem;
  }
  
  .champion-score {
    font-size: 1.3rem;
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
  
  .action-buttons .el-button {
    width: 90%;
    font-size: 0.9rem;
    padding: 10px 15px;
  }
  
  :deep(.el-table) {
    font-size: 0.8rem;
  }
}
</style> 