<template>
  <div class="exam-result-page sakura-theme">
    <!-- 动态樱花飘落效果 -->
    <div class="sakura-fall" v-for="i in 15" :key="i"></div>
    <!-- 樱花装饰元素 -->  
    <div class="sakura-decoration">
      <div class="sakura sakura-1"></div>
      <div class="sakura sakura-2"></div>
      <div class="sakura sakura-3"></div>
      <div class="sakura sakura-4"></div>
      <div class="sakura sakura-5"></div>
      <div class="sakura sakura-6"></div>
      <div class="sakura sakura-7"></div>
      <div class="sakura sakura-8"></div>
    </div>
    
    <!-- 加载状态 -->
    <div v-if="loading" class="loading-container">
      <div class="sakura-loader">  
        <div class="sakura-petal"></div>
        <div class="sakura-petal"></div>
        <div class="sakura-petal"></div>
        <div class="sakura-petal"></div>
        <div class="sakura-petal"></div>
      </div>
      <p>🌸 正在加载考试结果，请稍候...</p>
    </div>

    <!-- 主要内容 -->
    <div v-else-if="examRecord" class="result-container">
      <!-- 考试完成提示 -->
      <div class="completion-notice sakura-card">
        <div class="notice-content">
          <div class="notice-icon">🎉</div>
          <div class="notice-text">
            <h4>🎊 考试已完成</h4>
            <p>您的答卷已成功提交并批阅完成。请查看下方的详细成绩和分析报告。</p>
            <p class="notice-tip">🌸 考试已结束，无法再次修改答案。如需重新挑战，请返回考试列表选择新的考试。</p>
          </div>
        </div>
      </div>
      
      <!-- 考试基本信息 -->
      <div class="result-header sakura-gradient">
        <div class="header-left">
          <h2>🎓 考试结果</h2>
          <div class="exam-info">
            <p><strong>📋 试卷名称：</strong>{{ examRecord.paper.name }}</p>
            <p v-if="examRecord.studentName"><strong>👤 考生姓名：</strong>{{ examRecord.studentName }}</p>
            <p><strong>📅 考试时间：</strong>{{ formatDateTime(examRecord.startTime) }}</p>
          </div>
        </div>
        <div class="header-right">
          <el-tag :type="getStatusTagType(examRecord.status)" size="large" class="sakura-tag">
            {{ getStatusText(examRecord.status) }}
          </el-tag>
        </div>
      </div>

      <!-- 分数展示区域（合并分数和排名卡片） -->
      <div class="score-section">
        <div class="score-rank-card sakura-card">
          <div class="score-rank-main">
            <!-- 分数区块 -->
            <div class="score-block">
              <div class="score-badge">
                <div class="score-icon">🏆</div>
                <div class="score-main">
                  <div class="score-label">考试成绩</div>
                  <div class="score-number">
                    <span class="score-value">{{ examRecord.score || 0 }}</span>
                    <span class="score-divider">/</span>
                    <span class="score-total">{{ examRecord.paper.totalScore }}</span>
                  </div>
                  <div class="score-percentage">{{ scorePercentage }}%</div>
                  <div class="score-grade sakura-grade">{{ getGradeText(scorePercentage) }}</div>
                </div>
              </div>
            </div>
            <!-- 排名区块优化版 -->
            <div v-if="rankingInfo" class="rank-block sakura-gradient">
              <div class="rank-top">
                <div class="trophy-icon" :class="getTrophyClass()">{{ getTrophyEmoji() }}</div>
                <div class="rank-number-group">
                  <span class="rank-number-large">{{ rankingInfo.currentRank }}</span>
                  <span class="rank-suffix">名</span>
                </div>
                <div class="rank-title">本试卷排名</div>
              </div>
              <div class="rank-info">
                <div class="rank-participants">共 {{ rankingInfo.totalParticipants }} 人参与</div>
                <div class="rank-subtitle">{{ getRankingSubtitle() }}</div>
                <div class="rank-progress-bar">
                  <div class="progress-bar-inner" :style="{ width: `${100 - (rankingInfo.currentRank / rankingInfo.totalParticipants) * 100}%` }"></div>
                </div>
                <div class="rank-progress-tip">{{ getProgressTip() }}</div>
              </div>
            </div>
          </div>
          <!-- 激励与操作按钮合并到底部 -->
          <div class="score-rank-footer">
            <div v-if="rankingInfo" class="motivation-section">
              <div class="motivation-message" :class="getMotivationClass()">
                <span class="motivation-icon">{{ getMotivationIcon() }}</span>
                <span class="motivation-text">{{ getMotivationMessage() }}</span>
              </div>
            </div>
            <div class="challenge-actions">
              <el-button type="primary" size="small" @click="retakeChallenge" class="challenge-btn sakura-btn">🌸 再次挑战</el-button>
              <el-button type="success" size="small" @click="viewRanking" class="ranking-btn sakura-btn">🏆 查看排行榜</el-button>
            </div>
          </div>
        </div>
        <!-- 详细信息卡片保持原有结构 -->
        <div class="score-details sakura-card">
          <div class="score-details-header">
            <h3>📈 考试统计</h3>
          </div>
          <div class="detail-item">
            <div class="detail-icon">📊</div>
            <div class="detail-info">
              <div class="detail-label">得分率</div>
              <div class="detail-value">{{ scorePercentage }}%</div>
            </div>
          </div>
          <div class="detail-item">
            <div class="detail-icon">📝</div>
            <div class="detail-info">
              <div class="detail-label">题目总数</div>
              <div class="detail-value">{{ actualQuestionCount }} 道</div>
            </div>
          </div>
          <div class="detail-item">
            <div class="detail-icon">✅</div>
            <div class="detail-info">
              <div class="detail-label">答对题数</div>
              <div class="detail-value">{{ correctCount }} 道</div>
            </div>
          </div>
          <div class="detail-item">
            <div class="detail-icon">❌</div>
            <div class="detail-info">
              <div class="detail-label">错题数</div>
              <div class="detail-value">{{ wrongCount }} 道</div>
            </div>
          </div>
          <div class="detail-item">
            <div class="detail-icon">🔶</div>
            <div class="detail-info">
              <div class="detail-label">部分正确</div>
              <div class="detail-value">{{ partialCount }} 道</div>
            </div>
          </div>
          <div class="detail-item">
            <div class="detail-icon">⏰</div>
            <div class="detail-info">
              <div class="detail-label">用时</div>
              <div class="detail-value">{{ examDuration }}</div>
            </div>
          </div>
        </div>
      </div>

      <!-- 操作按钮 -->
      <div class="action-buttons">
        <!-- 返回首页按钮 -->
        <el-button 
          type="primary" 
          size="large"
          @click="goHome"
          icon="HomeFilled"
          class="sakura-btn"
        >
          🏠 返回首页
        </el-button>
        
        <!-- 查看考试列表按钮 -->
        <el-button 
          type="info" 
          size="large"
          @click="goToExamList"
          icon="List"
          class="sakura-btn"
        >
          📝 考试列表
        </el-button>
        
        <el-button 
          v-if="examRecord.status === '已批阅'" 
          type="success" 
          size="large"
          @click="downloadResult"
          icon="Download"
          class="sakura-btn"
        >
          📋 下载成绩单
        </el-button>
      </div>

      <!-- AI考试总评 -->
      <div v-if="examRecord.status === '已批阅' && examRecord.answers" class="ai-summary sakura-card">
        <h3>🤖 AI考试总评</h3>
        <div class="summary-content">
          <p>{{ examRecord.answers }}</p>
        </div>
      </div>

      <!-- 详细答题结果 -->
      <div v-if="examRecord.status === '已批阅'" class="detailed-results">
        <h3>📋 答题详情</h3>
        <div v-for="(answerRecord, index) in examRecord.answerRecords" :key="answerRecord.id" class="question-result-card sakura-card">
          <div class="question-header sakura-gradient-light">
            <div class="question-number">第{{ index + 1 }}题</div>
            <div class="question-score" :class="getScoreClassByRecord(answerRecord)">
              {{ answerRecord.score || 0 }} / {{ getQuestionMaxScore(answerRecord.questionId) }} 分
            </div>
          </div>
          
          <div class="question-content">
            <div class="question-title">
              <span class="question-type sakura-tag">{{ getQuestionTypeByRecord(answerRecord) }}</span>
              {{ getQuestionTitleByRecord(answerRecord) }}
            </div>
            
            <!-- 选择题选项展示 -->
            <div v-if="getQuestionByRecord(answerRecord)?.type === 'CHOICE' && getQuestionByRecord(answerRecord)?.choices" class="question-choices">
              <div class="choices-grid">
                <div v-for="(choice, idx) in getQuestionByRecord(answerRecord).choices" :key="idx" class="choice-item sakura-choice">
                  <div class="choice-label sakura-choice-label">{{ String.fromCharCode(65 + idx) }}</div>
                  <div class="choice-content">{{ choice.content }}</div>
                </div>
              </div>
            </div>
            
            <div class="answer-section">
              <div class="user-answer sakura-answer-user">
                <strong>💭 你的答案：</strong>
                <span class="answer-text">{{ getFormattedUserAnswer(answerRecord) }}</span>
              </div>
              <div class="correct-answer sakura-answer-correct">
                <strong>✅ 标准答案：</strong>
                <span class="answer-text correct">{{ getFormattedCorrectAnswer(answerRecord) }}</span>
              </div>
            </div>
            
            <!-- AI评语 - 只有简答题才显示 -->
            <div v-if="answerRecord.aiCorrection && getQuestionByRecord(answerRecord)?.type === 'TEXT'" class="ai-feedback sakura-feedback">
              <div class="feedback-header">
                <el-icon><ChatDotRound /></el-icon>
                <strong>AI评语</strong>
              </div>
              <p class="feedback-content">{{ answerRecord.aiCorrection }}</p>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 成绩单下载区域（隐藏） -->
    <div ref="downloadArea" class="download-area" style="position: absolute; left: -9999px; top: -9999px;">
      <div class="result-certificate sakura-gradient">
        <div class="certificate-header">
          <h1>🎓 考试成绩单</h1>
          <div class="certificate-decoration"></div>
        </div>
        
        <div class="certificate-body">
          <div class="student-info">
            <h2>{{ examRecord?.studentName || '考生' }}</h2>
            <p>于 {{ formatDateTime(examRecord?.endTime) }} 完成</p>
          </div>
          
          <div class="exam-details">
            <h3>{{ examRecord?.paper?.name }}</h3>
            <div class="score-display-cert" :class="scoreClass">
              <div class="score-main">{{ examRecord?.score || 0 }} / {{ examRecord?.paper?.totalScore }}</div>
              <div class="score-percentage-cert">{{ scorePercentage }}%</div>
            </div>
          </div>
          
          <div class="performance-stats">
            <div class="stat-item">
              <span>题目总数</span>
              <span>{{ actualQuestionCount }} 道</span>
            </div>
            <div class="stat-item">
              <span>答对题数</span>
              <span>{{ correctCount }} 道</span>
            </div>
            <div class="stat-item">
              <span>用时</span>
              <span>{{ examDuration }}</span>
            </div>
          </div>
          
          <div v-if="examRecord?.answers" class="ai-summary-cert">
            <h4>🤖 AI学习建议</h4>
            <p>{{ examRecord.answers }}</p>
          </div>
        </div>
        
        <div class="certificate-footer">
          <p>智能学习平台 · AI驱动</p>
          <p>{{ new Date().toLocaleDateString() }} 生成</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading, ChatDotRound, Download, Setting, HomeFilled, List, SuccessFilled } from '@element-plus/icons-vue'
import { getExamRecordById } from '../api/exam.js'
import html2canvas from 'html2canvas'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const examRecord = ref(null)
const downloadArea = ref(null)
const rankingInfo = ref(null)

// 计算属性
const scorePercentage = computed(() => {
  if (!examRecord.value || !examRecord.value.paper) return 0
  return Math.round((examRecord.value.score / examRecord.value.paper.totalScore) * 100)
})

const scoreClass = computed(() => {
  const percentage = scorePercentage.value
  if (percentage >= 90) return 'excellent'
  if (percentage >= 80) return 'good'
  if (percentage >= 60) return 'pass'
  return 'fail'
})

const correctCount = computed(() => {
  if (!examRecord.value?.answerRecords) return 0
  return examRecord.value.answerRecords.filter(record => record.isCorrect === 1).length
})

// 实际答题的题目数量
const actualQuestionCount = computed(() => {
  if (!examRecord.value?.answerRecords) return 0
  return examRecord.value.answerRecords.length
})

// 错题数量
const wrongCount = computed(() => {
  if (!examRecord.value?.answerRecords) return 0
  return examRecord.value.answerRecords.filter(record => record.isCorrect === 0).length
})

// 部分正确题数
const partialCount = computed(() => {
  if (!examRecord.value?.answerRecords) return 0
  return examRecord.value.answerRecords.filter(record => record.isCorrect === 2).length
})

const examDuration = computed(() => {
  if (!examRecord.value?.startTime || !examRecord.value?.endTime) return '未知'
  const start = new Date(examRecord.value.startTime)
  const end = new Date(examRecord.value.endTime)
  const diffMs = end - start
  const diffMins = Math.floor(diffMs / 60000)
  return `${diffMins} 分钟`
})

// 方法
const getStatusText = (status) => {
  const statusMap = {
    '进行中': '考试中',
    '已完成': '待批阅',
    '已批阅': '已完成'
  }
  return statusMap[status] || status
}

const getStatusTagType = (status) => {
  const typeMap = {
    '进行中': 'warning',
    '已完成': 'info',
    '已批阅': 'success'
  }
  return typeMap[status] || 'info'
}

const getQuestionTypeText = (type) => {
  const typeMap = {
    'CHOICE': '选择题',
    'JUDGE': '判断题',
    'TEXT': '简答题'
  }
  return typeMap[type] || '未知题型'
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return '未知时间'
  return new Date(dateTime).toLocaleString('zh-CN')
}

const getUserAnswer = (questionId) => {
  if (!examRecord.value?.answerRecords) return ''
  const record = examRecord.value.answerRecords.find(r => r.questionId === questionId)
  return record?.userAnswer || ''
}

const getQuestionScore = (questionId) => {
  if (!examRecord.value?.answerRecords) return 0
  const record = examRecord.value.answerRecords.find(r => r.questionId === questionId)
  return record?.score || 0
}

const getScoreClass = (questionId) => {
  const score = getQuestionScore(questionId)
  const question = examRecord.value.paper.questions.find(q => q.id === questionId)
  if (!question) return 'zero'
  
  const percentage = (score / question.paperScore) * 100
  if (percentage === 100) return 'full'
  if (percentage >= 60) return 'partial'
  return 'zero'
}

const getAIFeedback = (questionId) => {
  if (!examRecord.value?.answerRecords) return ''
  const record = examRecord.value.answerRecords.find(r => r.questionId === questionId)
  return record?.aiCorrection || ''
}

// 基于答题记录的辅助函数
const getQuestionByRecord = (answerRecord) => {
  if (!examRecord.value?.paper?.questions) return null
  return examRecord.value.paper.questions.find(q => q.id === answerRecord.questionId)
}

const getQuestionTitleByRecord = (answerRecord) => {
  const question = getQuestionByRecord(answerRecord)
  return question?.title || '题目信息缺失'
}

const getQuestionTypeByRecord = (answerRecord) => {
  const question = getQuestionByRecord(answerRecord)
  return getQuestionTypeText(question?.type || 'UNKNOWN')
}

const getQuestionMaxScore = (questionId) => {
  const question = examRecord.value?.paper?.questions?.find(q => q.id === questionId)
  return question?.paperScore || 10
}

// 格式化判断题答案显示
const formatJudgeAnswer = (answer) => {
  if (!answer) return '未作答'
  
  const answerStr = answer.toString().toUpperCase()
  
  // 处理各种格式的判断题答案
  switch (answerStr) {
    case 'T':
    case 'TRUE':
    case '正确':
    case '对':
      return '正确'
    case 'F':
    case 'FALSE':
    case '错误':
    case '错':
      return '错误'
    default:
      return answer
  }
}

// 获取格式化的用户答案
const getFormattedUserAnswer = (answerRecord) => {
  if (!answerRecord.userAnswer) return '未作答'
  
  const question = getQuestionByRecord(answerRecord)
  if (question?.type === 'JUDGE') {
    return formatJudgeAnswer(answerRecord.userAnswer)
  }
  
  return answerRecord.userAnswer
}

// 获取格式化的标准答案
const getFormattedCorrectAnswer = (answerRecord) => {
  const question = getQuestionByRecord(answerRecord)
  if (!question?.answer?.answer) return '答案信息缺失'
  
  if (question.type === 'JUDGE') {
    return formatJudgeAnswer(question.answer.answer)
  }
  
  return question.answer.answer
}

const getCorrectAnswerByRecord = (answerRecord) => {
  const question = getQuestionByRecord(answerRecord)
  return question?.answer?.answer || '答案信息缺失'
}

const getScoreClassByRecord = (answerRecord) => {
  const score = answerRecord.score || 0
  const maxScore = getQuestionMaxScore(answerRecord.questionId)
  
  if (score === 0) return 'zero'
  if (score === maxScore) return 'full'
  return 'partial'
}

// 获取成绩等级文本
const getGradeText = (percentage) => {
  if (percentage >= 90) return '优秀'
  if (percentage >= 80) return '良好'
  if (percentage >= 60) return '及格'
  return '不及格'
}

// 获取排名信息
const fetchRankingInfo = async (examRecordId, paperId) => {
  try {
    const response = await fetch(`http://localhost:8080/api/exam-records/ranking?paperId=${paperId}&limit=1000`)
    const result = await response.json()
    
    if (result.code === 200) {
      const rankings = result.data
      
      // 找到当前考试记录的排名
      const sortedRankings = rankings.sort((a, b) => b.score - a.score)
      const currentRankIndex = sortedRankings.findIndex(record => record.id === examRecordId)
      
      if (currentRankIndex !== -1) {
        const currentRank = currentRankIndex + 1
        const totalParticipants = rankings.length
        const beatCount = totalParticipants - currentRank
        const beatPercentage = totalParticipants > 1 ? Math.round((beatCount / (totalParticipants - 1)) * 100) : 0
        
        rankingInfo.value = {
          currentRank,
          totalParticipants,
          beatPercentage
        }
      }
    }
  } catch (error) {
    console.error('获取排名信息失败:', error)
    // 排名获取失败不影响页面显示
  }
}

// 获取考试结果
const fetchExamResult = async () => {
  loading.value = true
  try {
    const examRecordId = route.params.id || route.query.id
    console.log('获取考试结果，ID:', examRecordId)
    
    if (!examRecordId) {
      throw new Error('缺少考试记录ID')
    }
    
    const res = await getExamRecordById(examRecordId)
    examRecord.value = res.data
    console.log('加载的考试记录:', examRecord.value)
    
    // 添加详细的调试信息
    console.log('=== 考试结果调试信息 ===')
    console.log('考试总分:', examRecord.value.score)
    console.log('试卷满分:', examRecord.value.paper?.totalScore)
    console.log('试卷配置题目数:', examRecord.value.paper?.questionCount)
    console.log('实际答题记录数:', examRecord.value.answerRecords?.length)
    console.log('答题记录详情:', examRecord.value.answerRecords)
    
    if (examRecord.value.answerRecords) {
      const correctAnswers = examRecord.value.answerRecords.filter(record => record.isCorrect === 1)
      const wrongAnswers = examRecord.value.answerRecords.filter(record => record.isCorrect === 0)
      const partialAnswers = examRecord.value.answerRecords.filter(record => record.isCorrect === 2)
      
      console.log('完全正确的题目数:', correctAnswers.length)
      console.log('错误的题目数:', wrongAnswers.length)
      console.log('部分正确的题目数:', partialAnswers.length)
      
      // 检查每道题的分数
      examRecord.value.answerRecords.forEach((record, index) => {
        const question = examRecord.value.paper?.questions?.find(q => q.id === record.questionId)
        console.log(`第${index + 1}题 - 题目ID: ${record.questionId}, 得分: ${record.score}, 满分: ${question?.paperScore}, 正确性: ${record.isCorrect}`)
      })
    }
    
    console.log('=== 调试信息结束 ===')
    
    // 为每个题目预处理用户答案
    if (examRecord.value.paper?.questions) {
      examRecord.value.paper.questions.forEach(q => {
        q.userAnswer = getUserAnswer(q.id)
      })
    }
    
    // 获取排名信息
    if (examRecord.value.status === '已批阅') {
      await fetchRankingInfo(examRecord.value.id, examRecord.value.examId)
    }
  } catch (error) {
    console.error('加载考试结果失败:', error)
    ElMessage.error('加载考试结果失败')
  } finally {
    loading.value = false
  }
}

// 下载成绩单
const downloadResult = async () => {
  try {
    ElMessage.info('正在生成成绩单，请稍候...')
    
    // 使用html2canvas生成图片
    const canvas = await html2canvas(downloadArea.value, {
      backgroundColor: '#ffffff',
      scale: 2,
      useCORS: true,
      allowTaint: true
    })
    
    // 创建下载链接
    const link = document.createElement('a')
    link.download = `考试成绩单_${examRecord.value.studentName}_${new Date().toLocaleDateString()}.png`
    link.href = canvas.toDataURL('image/png')
    
    // 触发下载
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    
    ElMessage.success('成绩单下载成功！')
  } catch (error) {
    console.error('下载失败:', error)
    ElMessage.error('下载失败，请稍后重试')
  }
}

// 获取奖杯样式类
const getTrophyClass = () => {
  if (!rankingInfo.value) return ''
  const rank = rankingInfo.value.currentRank
  if (rank === 1) return 'trophy-gold'
  if (rank === 2) return 'trophy-silver'
  if (rank === 3) return 'trophy-bronze'
  if (rank <= 10) return 'trophy-top10'
  return 'trophy-normal'
}

// 获取奖杯表情
const getTrophyEmoji = () => {
  if (!rankingInfo.value) return '🏆'
  const rank = rankingInfo.value.currentRank
  if (rank === 1) return '🥇'
  if (rank === 2) return '🥈'
  if (rank === 3) return '🥉'
  if (rank <= 10) return '🏆'
  return '📊'
}

// 获取排名副标题
const getRankingSubtitle = () => {
  if (!rankingInfo.value) return ''
  const rank = rankingInfo.value.currentRank
  if (rank === 1) return '恭喜你获得第一名！'
  if (rank === 2) return '仅次于第一名！'
  if (rank === 3) return '站上领奖台！'
  if (rank <= 10) return '进入前十强！'
  if (rank <= 20) return '表现优秀！'
  return '继续努力！'
}

// 获取排名样式类
const getRankClass = () => {
  if (!rankingInfo.value) return ''
  const rank = rankingInfo.value.currentRank
  if (rank === 1) return 'rank-gold'
  if (rank === 2) return 'rank-silver'
  if (rank === 3) return 'rank-bronze'
  if (rank <= 10) return 'rank-top10'
  return 'rank-normal'
}

// 获取成就样式类
const getAchievementClass = () => {
  if (!rankingInfo.value) return ''
  const percentage = rankingInfo.value.beatPercentage
  if (percentage >= 90) return 'achievement-legendary'
  if (percentage >= 70) return 'achievement-excellent'
  if (percentage >= 50) return 'achievement-good'
  return 'achievement-normal'
}

// 获取成就图标
const getAchievementIcon = () => {
  if (!rankingInfo.value) return '⭐'
  const percentage = rankingInfo.value.beatPercentage
  if (percentage >= 90) return '👑'
  if (percentage >= 70) return '🌟'
  if (percentage >= 50) return '⭐'
  return '💪'
}

// 获取成就文本
const getAchievementText = () => {
  if (!rankingInfo.value) return ''
  const percentage = rankingInfo.value.beatPercentage
  if (percentage >= 90) return '传说级表现'
  if (percentage >= 70) return '卓越表现'
  if (percentage >= 50) return '优秀表现'
  return '继续加油'
}

// 获取超越百分比样式类
const getBeatClass = () => {
  if (!rankingInfo.value) return ''
  const percentage = rankingInfo.value.beatPercentage
  if (percentage >= 90) return 'beat-legendary'
  if (percentage >= 70) return 'beat-excellent'
  if (percentage >= 50) return 'beat-good'
  return 'beat-normal'
}

// 获取进度提示
const getProgressTip = () => {
  if (!rankingInfo.value) return ''
  const rank = rankingInfo.value.currentRank
  const total = rankingInfo.value.totalParticipants
  const percentage = ((total - rank) / total) * 100
  
  if (rank === 1) return '你已经是第一名了！'
  if (rank <= 3) return '冲击第一名！'
  if (rank <= 10) return '努力进入前三名！'
  if (percentage >= 70) return '向前十名进发！'
  return '每一次练习都是进步！'
}

// 获取激励样式类
const getMotivationClass = () => {
  if (!rankingInfo.value) return ''
  const rank = rankingInfo.value.currentRank
  if (rank <= 3) return 'motivation-champion'
  if (rank <= 10) return 'motivation-excellent'
  return 'motivation-encourage'
}

// 获取激励图标
const getMotivationIcon = () => {
  if (!rankingInfo.value) return '💪'
  const rank = rankingInfo.value.currentRank
  if (rank === 1) return '🎉'
  if (rank <= 3) return '🔥'
  if (rank <= 10) return '⚡'
  return '💪'
}

// 获取激励消息
const getMotivationMessage = () => {
  if (!rankingInfo.value) return ''
  const rank = rankingInfo.value.currentRank
  const score = examRecord.value?.score || 0
  const totalScore = examRecord.value?.paper?.totalScore || 100
  const percentage = Math.round((score / totalScore) * 100)
  
  if (rank === 1 && percentage >= 90) return '完美表现！你是真正的学霸！'
  if (rank === 1) return '恭喜夺冠！继续保持领先优势！'
  if (rank === 2) return '距离第一名只有一步之遥！'
  if (rank === 3) return '勇夺季军！向更高目标冲刺！'
  if (rank <= 10) return '进入前十强，实力不容小觑！'
  if (percentage >= 80) return '分数很高，排名还有提升空间！'
  return '每一次努力都会有收获，继续加油！'
}

// 再次挑战
const retakeChallenge = () => {
  // 跳转到本试卷的考试开始页面，用户可重新输入姓名开始考试
  if (examRecord.value && examRecord.value.paper && examRecord.value.paper.id) {
    // 跳转到 /exam/start/:paperId
    router.push(`/exam/start/${examRecord.value.paper.id}`)
  } else {
    // 如果没有试卷信息，回到考试列表
    ElMessage.warning('未获取到试卷信息，返回考试列表')
    router.push('/exam/list')
  }
}

// 查看排行榜
const viewRanking = () => {
  // 跳转到排行榜页面，并传递当前试卷ID参数
  if (examRecord.value && examRecord.value.paper && examRecord.value.paper.id) {
    // 跳转到 /exam-ranking?paperId=xxx
    router.push({ path: '/exam-ranking', query: { paperId: examRecord.value.paper.id } })
  } else {
    ElMessage.warning('未获取到试卷信息，无法查看排行榜')
  }
}

// 历史数据（示例数据，实际应该从后端获取）
const historicalData = ref(null)

// 获取分数变化
const getScoreChange = () => {
  // 示例逻辑，实际应该基于历史数据
  return '+5分'
}

// 获取分数变化样式类
const getScoreChangeClass = () => {
  return 'score-increase' // 或 'score-decrease', 'score-same'
}

// 获取排名变化
const getRankChange = () => {
  return '↑2位'
}

// 获取排名变化样式类
const getRankChangeClass = () => {
  return 'rank-increase' // 或 'rank-decrease', 'rank-same'
}

// 返回首页
const goHome = () => {
  router.push('/')
}

// 查看考试列表
const goToExamList = () => {
  router.push('/exam/list')
}

// 防止用户通过浏览器返回按钮回到已完成的考试页面
const preventBackToExam = () => {
  // 在历史记录中添加一个虚拟状态，防止直接返回到考试页面
  const currentUrl = window.location.href
  
  // 添加当前页面到历史记录（这样返回时还是当前页面）
  window.history.pushState({ page: 'exam-result', preventBack: true }, '', currentUrl)
  
  // 监听浏览器的 popstate 事件（返回按钮）
  const handlePopState = (event) => {
    console.log('检测到浏览器返回操作:', event.state)
    
    // 检查是否是我们设置的防返回状态
    if (event.state && event.state.preventBack) {
      // 如果是，再次推入当前状态，阻止返回
      window.history.pushState({ page: 'exam-result', preventBack: true }, '', currentUrl)
      ElMessage.warning('考试已完成，请使用页面上的按钮进行导航')
      return
    }
    
    // 如果用户试图返回到其他页面，检查上一页是否可能是考试页面
    const referrer = document.referrer
    console.log('来源页面:', referrer)
    
    if (referrer && (referrer.includes('/exam/') || referrer.includes('exam'))) {
      // 如果来源页面可能是考试页面，阻止返回并跳转到考试列表
      event.preventDefault()
      ElMessage.warning('考试已完成，不能返回到考试页面。正在跳转到考试列表...')
      
      // 延迟跳转，给用户看到提示
      setTimeout(() => {
        router.replace('/exam/list')
      }, 1500)
      
      // 重新推入当前状态
      window.history.pushState({ page: 'exam-result', preventBack: true }, '', currentUrl)
    } else {
      // 允许返回到非考试页面（如考试列表、首页等）
      console.log('允许返回到安全页面')
    }
  }
  
  // 添加页面卸载前的警告
  const handleBeforeUnload = (event) => {
    // 检查是否试图导航到考试页面
    const targetUrl = event.target?.activeElement?.href || ''
    if (targetUrl && targetUrl.includes('/exam/')) {
      event.preventDefault()
      event.returnValue = '考试已完成，确定要离开结果页面吗？'
      return '考试已完成，确定要离开结果页面吗？'
    }
  }
  
  // 添加事件监听器
  window.addEventListener('popstate', handlePopState)
  window.addEventListener('beforeunload', handleBeforeUnload)
  
  // 返回清理函数
  return () => {
    window.removeEventListener('popstate', handlePopState)
    window.removeEventListener('beforeunload', handleBeforeUnload)
  }
}

onMounted(() => {
  fetchExamResult()
  
  // 使用 replace 替换当前历史记录，防止返回到考试页面
  const currentPath = route.path
  const examId = route.params.id
  
  // 检查当前URL，如果是通过考试页面跳转来的，替换历史记录
  if (currentPath.includes('/exam-result/')) {
    // 使用 replace 模式，移除考试页面的历史记录
    router.replace({
      path: currentPath,
      query: { ...route.query, fromExam: 'true' }
    })
  }
  
  // 设置防止返回的监听器
  const cleanup = preventBackToExam()
  
  // 在组件卸载时清理
  onUnmounted(() => {
    cleanup()
  })
})
</script>

<style scoped>
/* 樱花主题基础样式 */
.sakura-theme {
  --sakura-pink: #ffccd5;
  --sakura-light: #fff0f3;
  --sakura-medium: #ff8fab;
  --sakura-dark: #e65c7c;
  --sakura-gradient: linear-gradient(135deg, #ffccd5 0%, #ff8fab 100%);
  --sakura-shadow: 0 4px 20px rgba(255, 143, 171, 0.2);
}

/* 主容器 */
.exam-result-page {
  min-height: 100vh;
  background-color: #fff8f9;
  background-image: 
    radial-gradient(var(--sakura-pink) 0.5px, transparent 0.5px),
    radial-gradient(var(--sakura-pink) 0.5px, #fff8f9 0.5px);
  background-size: 20px 20px;
  background-position: 0 0, 10px 10px;
  padding: 20px;
  position: relative;
  overflow: hidden;
}

/* 樱花飘落动画 */
.sakura-fall {
  position: absolute;
  top: -10%;
  width: 10px;
  height: 10px;
  background-color: var(--sakura-pink);
  border-radius: 50% 50% 50% 0;
  transform: rotate(-45deg);
  opacity: 0.8;
  animation: fall linear infinite;
}

/* 随机樱花大小和动画延迟 */
.sakura-fall:nth-child(odd) {
  width: 8px;
  height: 8px;
  animation-duration: 8s;
}

.sakura-fall:nth-child(even) {
  width: 12px;
  height: 12px;
  animation-duration: 12s;
}

.sakura-fall:nth-child(3n) {
  background-color: var(--sakura-light);
  animation-duration: 10s;
}

/* 樱花飘落动画 */
@keyframes fall {
  0% {
    transform: rotate(-45deg) translateX(0) translateY(0);
    opacity: 0;
  }
  10% {
    opacity: 0.8;
  }
  90% {
    opacity: 0.8;
  }
  100% {
    transform: rotate(-45deg) translateX(100px) translateY(100vh);
    opacity: 0;
  }
}

/* 加载状态 */
.loading-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 400px;
  color: var(--sakura-dark);
}

.sakura-loader {
  position: relative;
  width: 80px;
  height: 80px;
  margin-bottom: 20px;
}

.sakura-petal {
  position: absolute;
  width: 30px;
  height: 30px;
  background-color: var(--sakura-pink);
  border-radius: 50% 50% 50% 0;
  animation: rotate 3s linear infinite;
}

.sakura-petal:nth-child(1) { transform: rotate(0deg) translate(40px); animation-delay: 0s; }
.sakura-petal:nth-child(2) { transform: rotate(72deg) translate(40px); animation-delay: -0.6s; }
.sakura-petal:nth-child(3) { transform: rotate(144deg) translate(40px); animation-delay: -1.2s; }
.sakura-petal:nth-child(4) { transform: rotate(216deg) translate(40px); animation-delay: -1.8s; }
.sakura-petal:nth-child(5) { transform: rotate(288deg) translate(40px); animation-delay: -2.4s; }

@keyframes rotate {
  0% { transform: rotate(0deg) translate(40px) rotate(0deg); }
  100% { transform: rotate(360deg) translate(40px) rotate(-360deg); }
}

/* 主内容容器 */
.result-container {
  max-width: 1200px;
  margin: 0 auto;
  background: white;
  border-radius: 20px;
  box-shadow: var(--sakura-shadow);
  overflow: hidden;
  position: relative;
  border: 1px solid var(--sakura-pink);
}

/* 樱花装饰元素 */
.sakura-decoration {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 1;
}

.sakura {
  position: absolute;
  background-color: var(--sakura-pink);
  border-radius: 50% 50% 50% 0;
  opacity: 0.6;
}

.sakura-1 { top: 5%; left: 5%; width: 15px; height: 15px; transform: rotate(15deg); }
.sakura-2 { top: 15%; right: 10%; width: 10px; height: 10px; transform: rotate(45deg); }
.sakura-3 { bottom: 20%; left: 8%; width: 12px; height: 12px; transform: rotate(75deg); }
.sakura-4 { bottom: 10%; right: 15%; width: 8px; height: 8px; transform: rotate(105deg); }
.sakura-5 { top: 30%; left: 20%; width: 14px; height: 14px; transform: rotate(135deg); }
.sakura-6 { top: 40%; right: 25%; width: 9px; height: 9px; transform: rotate(165deg); }
.sakura-7 { bottom: 30%; left: 30%; width: 11px; height: 11px; transform: rotate(195deg); }
.sakura-8 { bottom: 25%; right: 35%; width: 7px; height: 7px; transform: rotate(225deg); }

/* 考试完成提示 */
.completion-notice {
  background: linear-gradient(135deg, #fff0f3 0%, #ffe6eb 100%);
  padding: 25px;
  border-radius: 15px;
  margin: 25px;
  border-left: 5px solid var(--sakura-medium);
  box-shadow: 0 4px 12px rgba(255, 143, 171, 0.15);
}

.notice-content {
  display: flex;
  align-items: flex-start;
}

.notice-icon {
  font-size: 48px;
  margin-right: 20px;
  color: var(--sakura-dark);
}

.notice-text h4 {
  color: var(--sakura-dark);
  margin-top: 0;
  margin-bottom: 10px;
  font-size: 22px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.notice-text p {
  margin: 5px 0;
  color: #555;
  line-height: 1.6;
}

.notice-tip {
  color: var(--sakura-medium);
  background-color: rgba(255, 204, 213, 0.2);
  padding: 8px 12px;
  border-radius: 12px;
  display: inline-block;
  margin-top: 12px;
  font-size: 14px;
}

/* 头部信息 */
.result-header {
  background: var(--sakura-gradient);
  color: white;
  padding: 30px 40px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  position: relative;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(255, 143, 171, 0.3);
}

.exam-info p {
  margin: 8px 0;
  font-size: 16px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.exam-info strong {
  min-width: 80px;
  display: inline-block;
}

.result-header::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='10' height='10' viewBox='0 0 10 10'%3E%3Ccircle cx='5' cy='5' r='1' fill='white' opacity='0.3'/%3E%3C/svg%3E");
}

.header-right .el-tag {
  background-color: white;
  color: var(--sakura-dark);
  border: none;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

/* 分数展示区域 */
.score-section {
  display: flex;
  align-items: stretch;
  justify-content: center;
  gap: 32px;
  padding: 40px;
  background-color: #fff8f9;
  flex-wrap: wrap;
  min-height: auto;
}

/* 分数卡片 */
.score-rank-card {
  background: white;
  border-radius: 20px;
  box-shadow: var(--sakura-shadow);
  padding: 25px;
  flex: 1;
  min-width: 300px;
  border-top: 5px solid var(--sakura-medium);
  transition: all 0.3s ease;
  display: flex;
  flex-direction: column;
}

.score-rank-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 25px rgba(255, 143, 171, 0.3);
}

.score-badge {
  background-color: white;
  border-radius: 15px;
  box-shadow: 0 5px 15px rgba(255, 143, 171, 0.1);
  padding: 25px;
  margin-bottom: 25px;
  text-align: center;
}

.score-icon {
  color: var(--sakura-dark);
  font-size: 32px;
  margin-bottom: 10px;
}

.score-main {
  text-align: center;
}

.score-label {
  font-size: 18px;
  color: #666;
  margin-bottom: 10px;
}

.score-number {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 5px;
  margin-bottom: 10px;
}

.score-value {
  color: var(--sakura-dark);
  font-size: 42px;
  font-weight: 700;
}

.score-divider {
  color: #999;
  font-size: 24px;
}

.score-total {
  color: #666;
  font-size: 24px;
  font-weight: 600;
}

.score-percentage {
  color: var(--sakura-dark);
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 10px;
}

.score-grade {
  background-color: var(--sakura-light);
  color: var(--sakura-dark);
  padding: 5px 15px;
  border-radius: 20px;
  font-weight: 600;
  margin-top: 10px;
  display: inline-block;
  font-size: 16px;
}

/* 详细信息卡片 */
.score-details {
  background: white;
  border-radius: 20px;
  box-shadow: var(--sakura-shadow);
  padding: 25px;
  flex: 1;
  min-width: 300px;
  border-top: 5px solid var(--sakura-medium);
  transition: all 0.3s ease;
}

.score-details:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 25px rgba(255, 143, 171, 0.3);
}

.score-details-header h3 {
  color: var(--sakura-dark);
  margin-top: 0;
  margin-bottom: 20px;
  font-size: 22px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--sakura-pink);
}

.detail-item {
  display: flex;
  align-items: center;
  margin-bottom: 15px;
  padding-bottom: 15px;
  border-bottom: 1px dashed var(--sakura-pink);
}

.detail-item:last-child {
  margin-bottom: 0;
  padding-bottom: 0;
  border-bottom: none;
}

.detail-item {
  display: flex;
  align-items: center;
  margin-bottom: 15px;
  padding-bottom: 15px;
  border-bottom: 1px dashed var(--sakura-pink);
}

.detail-item:last-child {
  border-bottom: none;
}

.detail-icon {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background-color: var(--sakura-light);
  color: var(--sakura-dark);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 15px;
  font-size: 18px;
}

.detail-label {
  font-weight: 500;
  color: #666;
  margin-bottom: 3px;
}

.detail-value {
  font-weight: 600;
  color: var(--sakura-dark);
  font-size: 18px;
}

/* 分数卡片 */
.score-rank-card {
  background: white;
  border-radius: 20px;
  box-shadow: var(--sakura-shadow);
  padding: 20px;
  flex: 1;
  min-width: 300px;
  border-top: 5px solid var(--sakura-medium);
}

.score-badge {
  background-color: white;
  border-radius: 15px;
  box-shadow: 0 5px 15px rgba(255, 143, 171, 0.1);
  padding: 20px;
  margin-bottom: 20px;
}

.score-icon {
  color: var(--sakura-dark);
}

.score-value {
  color: var(--sakura-dark);
}

.score-grade {
  background-color: var(--sakura-light);
  color: var(--sakura-dark);
  padding: 3px 15px;
  border-radius: 20px;
  font-weight: 600;
  margin-top: 10px;
}

/* 排名区块 */
.rank-block {
  background: linear-gradient(135deg, #fff0f3 0%, #ffe6eb 100%);
  border-radius: 15px;
  padding: 25px;
  margin-top: 25px;
  box-shadow: 0 4px 12px rgba(255, 143, 171, 0.15);
  border: 1px solid rgba(255, 143, 171, 0.2);
}

.rank-top {
  display: flex;
  align-items: center;
  justify-content: space-around;
  margin-bottom: 20px;
  padding: 20px;
  background-color: rgba(255, 255, 255, 0.8);
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.trophy-icon {
  font-size: 36px;
  margin-right: 15px;
}

.rank-number-group {
  display: flex;
  align-items: baseline;
}

.rank-number-large {
  font-size: 48px;
  font-weight: 700;
  color: var(--sakura-dark);
}

.rank-suffix {
  font-size: 20px;
  color: #666;
  margin-left: 5px;
}

.rank-title {
  font-size: 18px;
  color: var(--sakura-dark);
  font-weight: 600;
}

.rank-info {
  text-align: center;
}

.rank-participants {
  font-size: 16px;
  color: #666;
  margin-bottom: 10px;
}

.rank-subtitle {
  font-size: 16px;
  color: var(--sakura-dark);
  font-weight: 600;
  margin-bottom: 15px;
}

.rank-progress-bar {
  height: 12px;
  background-color: #f0f0f0;
  border-radius: 6px;
  overflow: hidden;
  margin-bottom: 10px;
}

.progress-bar-inner {
  height: 100%;
  background: var(--sakura-gradient);
  border-radius: 6px;
}

.rank-progress-tip {
  font-size: 14px;
  color: #666;
}

.trophy-icon {
  font-size: 24px;
}

.trophy-gold { color: #ffd700; }
.trophy-silver { color: #c0c0c0; }
.trophy-bronze { color: #cd7f32; }
.trophy-top10 { color: var(--sakura-medium); }

/* 激励消息 */
.motivation-section {
  background-color: rgba(255, 204, 213, 0.15);
  border-radius: 12px;
  padding: 20px;
  margin-top: 25px;
  text-align: center;
  border: 1px solid rgba(255, 143, 171, 0.2);
}

.motivation-message {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  font-size: 18px;
  font-weight: 600;
}

.motivation-icon {
  font-size: 24px;
}

.motivation-champion { 
  color: #ffd700; 
}

.motivation-excellent { 
  color: var(--sakura-dark); 
}

.motivation-encourage { 
  color: #666; 
}

.motivation-text {
  font-size: 16px;
}

.motivation-champion { color: #ffd700; }
.motivation-excellent { color: var(--sakura-dark); }
.motivation-encourage { color: #666; }

/* 按钮样式 */
.sakura-btn {
  background-color: var(--sakura-medium);
  border-color: var(--sakura-medium);
  color: white;
  transition: all 0.3s ease;
  min-width: 120px;
  padding: 12px 20px;
  font-size: 16px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.1);
}

.sakura-btn:hover {
  background-color: var(--sakura-dark);
  border-color: var(--sakura-dark);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(255, 143, 171, 0.3);
}

.challenge-actions {
  display: flex;
  justify-content: center;
  gap: 15px;
  margin-top: 25px;
  flex-wrap: wrap;
  padding: 10px;
}

.action-buttons {
  display: flex;
  justify-content: center;
  gap: 20px;
  padding: 30px;
  background-color: white;
  flex-wrap: wrap;
}

/* 详细信息卡片 */
.score-details {
  background: white;
  border-radius: 20px;
  box-shadow: var(--sakura-shadow);
  padding: 25px;
  flex: 1;
  min-width: 300px;
  border-top: 5px solid var(--sakura-medium);
  transition: all 0.3s ease;
}

.score-details:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 25px rgba(255, 143, 171, 0.3);
}

.detail-item {
  display: flex;
  align-items: center;
  margin-bottom: 15px;
  padding-bottom: 15px;
  border-bottom: 1px dashed var(--sakura-pink);
}

.detail-item:last-child {
  border-bottom: none;
}

.detail-icon {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background-color: var(--sakura-light);
  color: var(--sakura-dark);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 15px;
  font-size: 18px;
}

/* 答题详情卡片 */
.detailed-results {
  padding: 25px;
  background-color: white;
}

.question-result-card {
  background-color: white;
  border-radius: 15px;
  box-shadow: var(--sakura-shadow);
  margin-bottom: 25px;
  overflow: hidden;
  border: 1px solid var(--sakura-pink);
  transition: all 0.3s ease;
}

.question-result-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 16px rgba(255, 143, 171, 0.25);
}

.question-header {
  background: linear-gradient(90deg, #fff0f3 0%, #ffe6eb 100%);
  padding: 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.question-score {
  font-weight: 700;
  font-size: 18px;
}

.question-number {
  font-weight: 600;
  color: var(--sakura-dark);
}

.question-content {
  padding: 20px;
}

.question-type {
  background-color: var(--sakura-light);
  color: var(--sakura-dark);
  border: none;
  margin-right: 10px;
}

/* 选项样式 */
.choices-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 10px;
  margin: 15px 0;
}

.choice-item {
  display: flex;
  align-items: flex-start;
  padding: 10px 15px;
  border-radius: 10px;
  border: 1px solid var(--sakura-pink);
  background-color: white;
  transition: all 0.2s ease;
}

.choice-item:hover {
  background-color: var(--sakura-light);
}

.choice-label {
  font-weight: 600;
  color: var(--sakura-dark);
  margin-right: 10px;
  min-width: 20px;
  text-align: center;
}

/* 答案区域 */
.user-answer, .correct-answer {
  margin: 10px 0;
  padding: 10px 15px;
  border-radius: 10px;
}

.user-answer {
  background-color: #f8f9fa;
  border-left: 3px solid #409eff;
}

.correct-answer {
  background-color: #f0fff4;
  border-left: 3px solid #52c41a;
}

/* AI评语 */
.ai-feedback {
  margin-top: 15px;
  padding: 15px;
  border-radius: 10px;
  background-color: #fff0f3;
  border: 1px solid var(--sakura-pink);
}

.feedback-header {
  display: flex;
  align-items: center;
  margin-bottom: 10px;
  color: var(--sakura-dark);
}

/* 成绩单样式 */
.result-certificate {
  width: 800px;
  background: linear-gradient(135deg, #fff0f3 0%, #ffffff 100%);
  border-radius: 20px;
  padding: 50px;
  box-shadow: var(--sakura-shadow);
  border: 2px solid var(--sakura-pink);
  position: relative;
  overflow: hidden;
}

.result-certificate::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='20' height='20' viewBox='0 0 20 20'%3E%3Ccircle cx='10' cy='10' r='1' fill='%23ff8fab' opacity='0.2'/%3E%3C/svg%3E");
  pointer-events: none;
}

.certificate-header {
  text-align: center;
  margin-bottom: 30px;
  position: relative;
}

.certificate-header h1 {
  color: var(--sakura-dark);
  margin-bottom: 10px;
}

.certificate-decoration {
  height: 5px;
  background: var(--sakura-gradient);
  border-radius: 3px;
  width: 200px;
  margin: 0 auto;
}

.score-display-cert {
  text-align: center;
  padding: 30px;
  margin: 20px 0;
  border-radius: 15px;
  background-color: white;
  box-shadow: var(--sakura-shadow);
}

.score-main {
  font-size: 48px;
  font-weight: bold;
  color: var(--sakura-dark);
}

/* AI考试总评 */
.ai-summary {
  background: linear-gradient(135deg, #fff0f3 0%, #ffe6eb 100%);
  padding: 25px;
  border-radius: 15px;
  margin: 25px;
  border-left: 5px solid var(--sakura-medium);
  box-shadow: 0 4px 12px rgba(255, 143, 171, 0.15);
}

.ai-summary h3 {
  color: var(--sakura-dark);
  margin-top: 0;
  margin-bottom: 15px;
  font-size: 22px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.summary-content {
  line-height: 1.6;
  color: #555;
  font-size: 16px;
}

/* 答题详情标题 */
.detailed-results h3 {
  color: var(--sakura-dark);
  font-size: 22px;
  margin: 20px;
  padding-left: 10px;
  border-left: 4px solid var(--sakura-medium);
  display: flex;
  align-items: center;
  gap: 10px;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .result-header {
    flex-direction: column;
    align-items: flex-start;
    padding: 20px;
  }
  
  .header-right {
    margin-top: 15px;
  }
  
  .score-section {
    flex-direction: column;
    padding: 20px;
    gap: 20px;
  }
  
  .action-buttons {
    flex-direction: column;
    padding: 30px 20px;
    gap: 15px;
  }
  
  .result-certificate {
    width: 100%;
    padding: 30px 20px;
  }
  
  .ai-summary h3, .detailed-results h3 {
    font-size: 20px;
  }
  
  .score-badge {
    padding: 20px;
  }
  
  .rank-top {
    flex-direction: column;
    gap: 15px;
  }
  
  .score-number {
    flex-wrap: wrap;
  }
  
  .score-value {
    font-size: 36px;
  }
  
  .score-total {
    font-size: 20px;
  }
  
  .detail-item {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .detail-icon {
    margin-bottom: 8px;
  }
  
  .challenge-actions {
    flex-direction: column;
    gap: 10px;
  }
  
  .sakura-btn {
    width: 100%;
  }
}

@media (max-width: 480px) {
  .exam-result-page {
    padding: 10px;
  }
  
  .result-container {
    margin: 10px auto;
  }
  
  .result-header {
    padding: 15px;
  }
  
  .score-section {
    padding: 15px;
  }
  
  .score-rank-card, .score-details {
    padding: 20px;
  }
  
  .score-value {
    font-size: 32px;
  }
  
  .rank-number-large {
    font-size: 40px;
  }
  
  .motivation-message {
    flex-direction: column;
    gap: 8px;
  }
  
  .action-buttons {
    padding: 20px 15px;
  }
}
</style> 