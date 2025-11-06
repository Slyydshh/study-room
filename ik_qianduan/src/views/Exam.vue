<template>
  <div class="exam-container">
    <!-- AI智能判卷进度遮罩 -->
    <div v-if="isGrading" class="grading-overlay">
      <div class="grading-content">
        <div class="grading-icon">
          <el-icon class="is-loading"><Loading /></el-icon>
        </div>
        <h3>🤖 AI智能判卷中...</h3>
        <p>系统正在使用人工智能对您的试卷进行批改，请稍候</p>
        <div class="grading-progress">
          <el-progress :percentage="gradingProgress" :stroke-width="8" status="success" striped striped-flow />
          <p class="progress-text">{{ gradingStatusText }}</p>
        </div>
      </div>
    </div>
    
    <!-- 考试头部区域 -->
    <div class="exam-header">
      <div class="header-left">
         <h1 class="paper-title">{{ examRecord.paper?.name || '在线考试' }}</h1>
        <div class="student-info" v-if="examRecord.studentName">
          <el-icon><User /></el-icon>
          <span>考生：{{ examRecord.studentName }}</span>
        </div>
      </div>
      <div class="header-right">
        <div class="timer-display">
          <el-icon><Timer /></el-icon>
          <span class="time-text">剩余时间: {{ formattedTime }}</span>
        </div>
        <el-progress 
          :percentage="progressPercentage" 
          :stroke-width="10" 
          class="timer-progress"
          :show-text="false"
        />
      </div>
    </div>

    <!-- 试题区域 -->
    <div class="question-area" v-if="examRecord.paper">
      <div v-for="(group, type) in groupedQuestions" :key="type" class="question-group">
        <h2 class="group-title">{{ getQuestionTypeName(type) }}</h2>
        <div v-for="(question, index) in group" :key="question.id" class="question-card">
          <div class="question-title">
            <div class="question-header">
              <span class="question-number">第 {{ question.globalIndex }} 题</span>
              <span class="question-score">({{ question.paperScore }}分)</span>
            </div>
            <p class="question-content">{{ question.title }}</p>
          </div>
          <div class="question-options">
            <!-- 单选题 -->
            <el-radio-group v-if="question.type === 'CHOICE' && !question.multi" v-model="answers[question.id]" class="choice-options">
              <el-radio 
                v-for="(choice, optIndex) in question.choices" 
                :key="choice.id" 
                :label="getOptionLabel(optIndex)" 
                class="option-item"
              >
                <span class="option-label">{{ getOptionLabel(optIndex) }}.</span>
                <span class="option-content">{{ choice.content }}</span>
              </el-radio>
            </el-radio-group>
            <!-- 多选题 -->
            <el-checkbox-group v-if="question.type === 'CHOICE' && question.multi" v-model="answers[question.id]" class="choice-options">
              <el-checkbox
                v-for="(choice, optIndex) in question.choices"
                :key="choice.id"
                :label="getOptionLabel(optIndex)"
                class="option-item"
              >
                <span class="option-label">{{ getOptionLabel(optIndex) }}.</span>
                <span class="option-content">{{ choice.content }}</span>
              </el-checkbox>
            </el-checkbox-group>
            <!-- 判断题 -->
            <el-radio-group v-else-if="question.type === 'JUDGE'" v-model="answers[question.id]" class="judge-options">
              <el-radio label="T" class="judge-item">正确</el-radio>
              <el-radio label="F" class="judge-item">错误</el-radio>
            </el-radio-group>
            <!-- 简答题 -->
            <el-input 
              v-else-if="question.type === 'TEXT'" 
              type="textarea" 
              :rows="5" 
              placeholder="请输入你的答案（禁止粘贴，请手动输入）"
              v-model="answers[question.id]"
              class="text-input"
              @paste.prevent="handlePasteAttempt"
              @contextmenu.prevent="handleRightClick"
              @keydown="handleKeyDown"
              autocomplete="off"
              spellcheck="false"
            />
          </div>
        </div>
      </div>
    </div>
    
    <!-- 提交按钮区域 -->
    <div class="submission-footer">
       <el-button type="primary" size="large" @click="submit" :loading="isSubmitting" class="submit-button">
         <span v-if="!isSubmitting">提交答卷</span>
         <span v-else>提交中...</span>
       </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { getExamRecordById, submitAnswers } from '../api/exam.js';
import { Timer, User, Loading } from '@element-plus/icons-vue';

const route = useRoute();
const router = useRouter();

const examRecord = ref({});
const answers = ref({});
const timer = ref(null);
const remainingTime = ref(0);
const totalTime = ref(0);
const isSubmitting = ref(false);
const isGrading = ref(false);
const gradingProgress = ref(0);
const gradingStatusText = ref('');

const getExamData = async () => {
  try {
    const res = await getExamRecordById(route.params.id);
    examRecord.value = res.data;
    console.log(examRecord.value);
    // 检查考试状态，如果已完成则自动跳转到结果页面
    if (examRecord.value.status === 'COMPLETED' || examRecord.value.status === '已批阅') {
      ElMessage.warning({
        message: '该考试已完成，正在跳转到结果页面...',
        duration: 2000,
        showClose: false
      });
      
      // 延迟跳转，让用户看到提示信息
      setTimeout(() => {
        router.replace(`/exam-result/${route.params.id}`);
      }, 2000);
      return;
    }
    
    // 如果考试尚未开始或状态异常，也进行相应处理
    if (examRecord.value.status !== '进行中' && examRecord.value.status !== 'IN_PROGRESS') {
      ElMessage.error({
        message: '考试状态异常，正在跳转到考试列表...',
        duration: 2000,
        showClose: false
      });
      
      setTimeout(() => {
        router.replace('/exam/list');
      }, 2000);
      return;
    }
    
    // 正常的考试逻辑
    totalTime.value = (examRecord.value.paper?.duration || 0) * 60;
    remainingTime.value = totalTime.value;
    startTimer();
  } catch (error) {
    console.error('加载考试信息失败:', error);
    console.error('加载考试信息失败:', error);
    console.error('加载考试信息失败:', error);
    console.error('加载考试信息失败:', error);
    ElMessage.error('加载考试信息失败，正在跳转到考试列表...');
    setTimeout(() => {
      router.replace('/exam/list');
    }, 2000);
  }
};

const startTimer = () => {
  timer.value = setInterval(() => {
    if (remainingTime.value > 0) {
      remainingTime.value--;
    } else {
      clearInterval(timer.value);
      // 时间到时强制交卷，不给选择机会
      ElMessage.error({
        message: '⏰ 考试时间已到！系统将在3秒后自动交卷...',
        duration: 3000,
        showClose: false
      });
      
      // 禁用所有输入控件，防止继续答题
      disableAllInputs();
      
      // 3秒后强制提交
      setTimeout(() => {
        forceSubmit();
      }, 3000);
    }
  }, 1000);
};

// 禁用所有输入控件的函数
const disableAllInputs = () => {
  // 禁用所有单选框
  const radioInputs = document.querySelectorAll('.el-radio__input input');
  radioInputs.forEach(input => {
    input.disabled = true;
  });
  
  // 禁用所有多选框
  const checkboxInputs = document.querySelectorAll('.el-checkbox__input input');
  checkboxInputs.forEach(input => {
    input.disabled = true;
  });
  
  // 禁用所有文本框
  const textareas = document.querySelectorAll('.el-textarea__inner');
  textareas.forEach(textarea => {
    textarea.disabled = true;
    textarea.style.backgroundColor = '#f5f5f5';
    textarea.style.cursor = 'not-allowed';
  });
  
  // 在页面顶部显示时间到期提示
  showTimeUpOverlay();
};

// 显示时间到期遮罩
const showTimeUpOverlay = () => {
  const overlay = document.createElement('div');
  overlay.className = 'time-up-overlay';
  overlay.innerHTML = `
    <div class="time-up-content">
      <div class="time-up-icon">⏰</div>
      <h3>考试时间已到</h3>
      <p>系统正在自动交卷，请稍候...</p>
      <div class="countdown-progress"></div>
    </div>
  `;
  document.body.appendChild(overlay);
};

// 强制交卷函数（时间到期时调用）
const forceSubmit = async () => {
  // 防止重复提交
  if (isSubmitting.value) {
    console.log('正在提交中，跳过重复提交');
    return;
  }
  
  isSubmitting.value = true;
  
  try {
    const examRecordId = route.params.id;
    
    if (!examRecordId || examRecordId === 'undefined') {
      throw new Error('考试记录ID无效，请重新开始考试');
    }
    
    // 检查是否已经提交过
    if (examRecord.value.status === 'COMPLETED') {
      console.log('考试已完成，直接跳转结果页面');
      ElMessage.success('考试已完成，正在跳转到结果页面...');
      setTimeout(() => {
        router.push(`/exam-result/${examRecordId}`);
      }, 1500);
      return;
    }
    
    const formattedAnswers = Object.entries(answers.value).map(([questionId, answer]) => ({
      questionId: Number(questionId),
      userAnswer: Array.isArray(answer) ? answer.sort().join(',') : answer
    }));
    
    await submitAnswers(examRecordId, formattedAnswers);
    
    // 移除时间到期遮罩
    const overlay = document.querySelector('.time-up-overlay');
    if (overlay) {
      overlay.remove();
    }
    
    ElMessage.success('时间到期，系统已自动交卷！');
    
    // 显示AI判卷进度
    isGrading.value = true;
    gradingProgress.value = 0;
    gradingStatusText.value = '正在分析试卷内容...';
    
    // 模拟AI判卷进度
    const progressInterval = setInterval(() => {
      if (gradingProgress.value < 30) {
        gradingProgress.value += 5;
        gradingStatusText.value = '正在分析试卷内容...';
      } else if (gradingProgress.value < 60) {
        gradingProgress.value += 3;
        gradingStatusText.value = '正在智能批改客观题...';
      } else if (gradingProgress.value < 90) {
        gradingProgress.value += 2;
        gradingStatusText.value = '正在AI评估主观题...';
      } else if (gradingProgress.value < 100) {
        gradingProgress.value += 1;
        gradingStatusText.value = '正在生成考试报告...';
      }
    }, 300);
    
    // 等待3-5秒后跳转（给用户足够的视觉反馈）
    setTimeout(() => {
      clearInterval(progressInterval);
      gradingProgress.value = 100;
      gradingStatusText.value = '批改完成！正在跳转到结果页面...';
      
      setTimeout(() => {
        isGrading.value = false;
        router.push(`/exam-result/${examRecordId}`);
      }, 1000);
    }, 4000);
    
  } catch (error) {
    console.error('自动交卷失败:', error);
    
    // 移除时间到期遮罩
    const overlay = document.querySelector('.time-up-overlay');
    if (overlay) {
      overlay.remove();
    }
    
    // 如果是重复提交错误，直接跳转
    if (error.message && error.message.includes('已完成')) {
      ElMessage.success('考试已完成，正在跳转到结果页面...');
      setTimeout(() => {
        router.push(`/exam-result/${route.params.id}`);
      }, 1500);
    } else {
      ElMessage.error('自动交卷失败，正在跳转到结果页面...');
      setTimeout(() => {
        router.push(`/exam-result/${route.params.id}`);
      }, 2000);
    }
  } finally {
    isSubmitting.value = false;
  }
};

// 格式化时间显示
const formattedTime = computed(() => {
  const minutes = Math.floor(remainingTime.value / 60);
  const seconds = remainingTime.value % 60;
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
});

// 进度条百分比
const progressPercentage = computed(() => {
  if (totalTime.value === 0) return 0;
  const passedTime = totalTime.value - remainingTime.value;
  return Math.floor((passedTime / totalTime.value) * 100);
});

const getOptionLabel = (index) => {
  return String.fromCharCode(65 + index); // A, B, C, D...
};

const groupedQuestions = computed(() => {
  if (!examRecord.value.paper?.questions) {
    return {};
  }
  let globalIndex = 0;
  const groups = examRecord.value.paper.questions.reduce((acc, q) => {
    q.globalIndex = ++globalIndex; // 添加全局索引

    // 初始化答案容器
    if (q.type === 'CHOICE' && q.multi) {
      answers.value[q.id] = []; // 多选题初始化为空数组
    } else {
      answers.value[q.id] = ''; // 其他题型初始化为空字符串
    }

    if (!acc[q.type]) {
      acc[q.type] = [];
    }
    acc[q.type].push(q);
    return acc;
  }, {});
  return groups;
});

const getQuestionTypeName = (type) => {
  const map = {
    'CHOICE': '一、选择题',
    'JUDGE': '二、判断题',
    'TEXT': '三、简答题'
  };
  return map[type] || '其他题目';
};

const submit = async () => {
  // 防止重复提交
  if (isSubmitting.value) {
    ElMessage.warning('正在交卷中，请稍候...');
    return;
  }
  
  // 检查是否已经提交过
  if (examRecord.value.status === 'COMPLETED') {
    ElMessage.success('考试已完成，正在跳转到结果页面...');
    setTimeout(() => {
      router.push(`/exam-result/${route.params.id}`);
    }, 1500);
    return;
  }
  
  try {
    await ElMessageBox.confirm(
      '确定要交卷吗？交卷后将无法修改答案。',
      '确认交卷',
      {
        confirmButtonText: '确定交卷',
        cancelButtonText: '继续答题',
        type: 'warning',
      }
    );
  } catch (error) {
    return;
  }

  isSubmitting.value = true;
  const formattedAnswers = Object.entries(answers.value).map(([questionId, answer]) => ({
    questionId: Number(questionId),
    // 对多选题的答案(数组)进行处理
    userAnswer: Array.isArray(answer) ? answer.sort().join(',') : answer
  }));
  
  try {
    // 获取考试记录ID，添加调试信息
    const examRecordId = route.params.id;
    console.log('当前考试记录ID:', examRecordId);
    console.log('提交的答案:', formattedAnswers);
    
    if (!examRecordId || examRecordId === 'undefined') {
      throw new Error('考试记录ID无效，请重新开始考试');
    }
    
    // 提交答案
    await submitAnswers(examRecordId, formattedAnswers);
    ElMessage.success('交卷成功！');
    
    // 显示AI判卷进度
    isGrading.value = true;
    gradingProgress.value = 0;
    gradingStatusText.value = '正在分析试卷内容...';
    
    // 模拟AI判卷进度
    const progressInterval = setInterval(() => {
      if (gradingProgress.value < 30) {
        gradingProgress.value += 5;
        gradingStatusText.value = '正在分析试卷内容...';
      } else if (gradingProgress.value < 60) {
        gradingProgress.value += 3;
        gradingStatusText.value = '正在智能批改客观题...';
      } else if (gradingProgress.value < 90) {
        gradingProgress.value += 2;
        gradingStatusText.value = '正在AI评估主观题...';
      } else if (gradingProgress.value < 100) {
        gradingProgress.value += 1;
        gradingStatusText.value = '正在生成考试报告...';
      }
    }, 300);
    
    // 等待3-5秒后跳转（给用户足够的视觉反馈）
    setTimeout(() => {
      clearInterval(progressInterval);
      gradingProgress.value = 100;
      gradingStatusText.value = '批改完成！正在跳转到结果页面...';
      
      setTimeout(() => {
        isGrading.value = false;
        // 跳转到结果页面，使用路径参数而不是query参数
        router.push(`/exam-result/${examRecordId}`);
      }, 1000);
    }, 4000);
    
  } catch (error) {
    console.error('提交试卷失败:', error);
    
    // 如果是重复提交错误，直接跳转
    if (error.message && error.message.includes('已完成')) {
      ElMessage.success('考试已完成，正在跳转到结果页面...');
      isGrading.value = false;
      setTimeout(() => {
        router.push(`/exam-result/${route.params.id}`);
      }, 1500);
    } else {
      ElMessage.error(error.message || '交卷失败，请稍后重试');
      isGrading.value = false;
    }
  } finally {
    isSubmitting.value = false;
  }
};

// 禁止粘贴相关函数
const handlePasteAttempt = () => {
  ElMessage.warning('为保证考试公平性，简答题禁止粘贴内容，请手动输入答案！');
};

const handleRightClick = () => {
  ElMessage.warning('考试期间禁止右键操作！');
};

const handleKeyDown = (event) => {
  // 阻止Ctrl+V粘贴
  if ((event.ctrlKey || event.metaKey) && event.key === 'v') {
    event.preventDefault();
    ElMessage.warning('为保证考试公平性，简答题禁止粘贴内容，请手动输入答案！');
    return;
  }
  
  // 阻止Ctrl+A全选（可选，根据需要启用）
  // if ((event.ctrlKey || event.metaKey) && event.key === 'a') {
  //   event.preventDefault();
  //   ElMessage.warning('考试期间禁止全选操作！');
  //   return;
  // }
  
  // 阻止F12开发者工具（可选）
  if (event.key === 'F12') {
    event.preventDefault();
    ElMessage.warning('考试期间禁止打开开发者工具！');
    return;
  }
};

onMounted(() => {
  getExamData();
});

onUnmounted(() => {
  clearInterval(timer.value);
});
</script>

<style scoped>
/* 考试容器主体 */
.exam-container {
  max-width: 1000px;
  margin: 20px auto;
  background-color: #ffffff;
  border-radius: 16px;
  box-shadow: 0 10px 30px rgba(255, 182, 193, 0.2);
  overflow: hidden;
  position: relative;
  border: 1px solid #ffebee;
}

/* 考试头部样式 */
.exam-header {
  background: linear-gradient(120deg, #ffafbd, #ffc3a0);
  padding: 25px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 20px;
  color: #880e4f;
}

.header-left .paper-title {
  font-size: 26px;
  font-weight: 600;
  margin: 0 0 10px 0;
  color: #880e4f;
}

.student-info {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
  font-weight: 500;
  color: #880e4f;
}

.header-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 12px;
  min-width: 220px;
}

.timer-display {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 600;
  font-size: 20px;
  color: #880e4f;
}

.timer-display .el-icon {
  font-size: 24px;
}

.time-text {
  font-family: 'Courier New', monospace;
}

.timer-progress {
  width: 100%;
}

.timer-progress :deep(.el-progress-bar__outer) {
  background-color: rgba(255, 255, 255, 0.5);
  border-radius: 10px;
}

.timer-progress :deep(.el-progress-bar__inner) {
  background: linear-gradient(90deg, #ff4081, #f50057);
  border-radius: 10px;
}

/* 题目区域样式 */
.question-area {
  padding: 30px;
}

.question-group {
  margin-bottom: 40px;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 15px rgba(255, 182, 193, 0.15);
  border: 1px solid #ffcdd2;
}

.group-title {
  font-size: 20px;
  font-weight: 600;
  margin: 0;
  padding: 20px 25px;
  background: linear-gradient(90deg, #fff0f5, #ffebee);
  color: #880e4f;
  border-bottom: 1px solid #ffcdd2;
}

.question-card {
  padding: 30px;
  border-bottom: 1px solid #fff0f5;
  background-color: #ffffff;
  transition: all 0.3s ease;
}

.question-card:hover {
  background-color: #fff5f7;
  box-shadow: 0 4px 10px rgba(255, 182, 193, 0.1);
}

.question-card:last-child {
  border-bottom: none;
}

.question-title {
  margin-bottom: 20px;
}

.question-header {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 15px;
}

.question-number {
  font-weight: 700;
  color: #ff4081;
  font-size: 18px;
  background: rgba(255, 188, 199, 0.2);
  padding: 5px 12px;
  border-radius: 20px;
}

.question-score {
  font-weight: 600;
  color: #f50057;
  font-size: 16px;
}

.question-content {
  margin: 0;
  color: #444;
  line-height: 1.7;
  font-size: 17px;
  font-weight: 500;
}

/* 选择题选项样式 */
.choice-options {
  display: flex;
  flex-direction: column;
  gap: 15px;
  align-items: flex-start;
  width: 100%;
  padding: 10px 0;
}

.choice-options .option-item {
  display: flex;
  align-items: center;
  padding: 16px 20px;
  border: 2px solid #ffcdd2;
  background-color: #fff5f7;
  cursor: pointer;
  margin: 0;
  border-radius: 10px;
  transition: all 0.2s ease;
  width: 100%;
  max-width: 700px;
}

.choice-options .option-item:hover {
  border-color: #ff80ab;
  background-color: #ffebee;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(255, 182, 193, 0.15);
}

.choice-options .el-radio {
  width: 100%;
}

.choice-options .el-radio__input {
  margin-top: 2px;
}

.choice-options .el-radio__label {
  width: 100%;
  padding: 0;
}

.choice-options .el-checkbox {
  width: 100%;
}

.choice-options .el-checkbox__input {
  margin-top: 2px;
}

.choice-options .el-checkbox__label {
  width: 100%;
  padding: 0;
}

.choice-options .el-radio__input.is-checked + .el-radio__label,
.choice-options .el-checkbox__input.is-checked + .el-checkbox__label {
  border-color: #ff4081;
  background-color: #ffccd5;
}

.option-label {
  font-weight: 700;
  color: #ff4081;
  margin-right: 12px;
  min-width: 28px;
  font-size: 17px;
}

.option-content {
  flex: 1;
  color: #555;
  line-height: 1.6;
  font-weight: 500;
  font-size: 16px;
}

/* 判断题样式 */
.judge-options {
  display: flex;
  gap: 20px;
  justify-content: flex-start;
  padding: 10px 0;
}

.judge-options .judge-item {
  padding: 15px 30px;
  border: 2px solid #ffcdd2;
  background-color: #fff5f7;
  color: #ff4081;
  font-weight: 600;
  cursor: pointer;
  margin: 0;
  min-width: 100px;
  text-align: center;
  border-radius: 10px;
  transition: all 0.2s ease;
  font-size: 17px;
}

.judge-options .judge-item:hover {
  border-color: #ff80ab;
  background-color: #ffebee;
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(255, 182, 193, 0.15);
}

.judge-options .el-radio__input.is-checked + .el-radio__label {
  border-color: #ff4081;
  background-color: #ffccd5;
  color: #880e4f;
}

/* 简答题输入框样式 */
.text-input {
  margin-top: 12px;
  display: flex;
  justify-content: flex-start;
  width: 100%;
  padding: 10px 0;
}

.text-input .el-textarea {
  max-width: 700px;
  width: 100%;
}

.text-input .el-textarea__inner {
  border: 2px solid #ffcdd2;
  padding: 20px;
  font-size: 16px;
  line-height: 1.6;
  resize: vertical;
  background-color: #fff5f7;
  border-radius: 10px;
  transition: all 0.2s ease;
  min-height: 150px;
}

.text-input .el-textarea__inner:focus {
  border-color: #ff4081;
  outline: none;
  box-shadow: 0 0 0 4px rgba(255, 188, 199, 0.3);
  background-color: #ffffff;
}

/* 提交按钮区域 */
.submission-footer {
  text-align: center;
  padding: 35px;
  background: linear-gradient(90deg, #fff0f5, #ffebee);
}

.submit-button {
  padding: 16px 50px;
  font-size: 18px;
  font-weight: 600;
  background: linear-gradient(120deg, #ffafbd, #ffc3a0);
  border: none;
  color: #880e4f;
  border-radius: 30px;
  box-shadow: 0 6px 20px rgba(255, 182, 193, 0.4);
  transition: all 0.3s ease;
  position: relative;
  overflow: hidden;
}

.submit-button:hover {
  transform: translateY(-3px);
  box-shadow: 0 10px 25px rgba(255, 182, 193, 0.5);
}

.submit-button:active {
  transform: translateY(0);
}

/* AI判卷遮罩样式 */
.grading-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 1000;
}

.grading-content {
  background: linear-gradient(135deg, #fff0f5, #ffebee);
  padding: 45px;
  border-radius: 15px;
  text-align: center;
  max-width: 450px;
  width: 90%;
  box-shadow: 0 25px 50px rgba(0, 0, 0, 0.2);
  border: 2px solid #ffcdd2;
}

.grading-content h3 {
  margin: 0 0 20px 0;
  font-size: 24px;
  font-weight: 600;
  color: #880e4f;
}

.grading-content p {
  margin: 0 0 30px 0;
  font-size: 17px;
  color: #880e4f;
  line-height: 1.6;
}

.grading-icon {
  margin-bottom: 25px;
}

.grading-icon .el-icon {
  font-size: 50px;
  color: #ff4081;
}

.grading-progress {
  margin-bottom: 25px;
}

.progress-text {
  margin-top: 15px;
  font-size: 16px;
  font-weight: 500;
  color: #880e4f;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .exam-container {
    margin: 10px;
  }
  
  .exam-header {
    padding: 20px;
    flex-direction: column;
    text-align: center;
    gap: 15px;
  }
  
  .header-right {
    width: 100%;
    align-items: center;
  }
  
  .question-area {
    padding: 20px;
  }
  
  .question-card {
    padding: 20px;
  }
  
  .question-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }
  
  .choice-options .option-item {
    max-width: none;
  }
  
  .judge-options {
    justify-content: center;
    flex-wrap: wrap;
  }
  
  .text-input .el-textarea {
    max-width: none;
  }
  
  .paper-title {
    font-size: 22px;
  }
  
  .group-title {
    font-size: 18px;
    padding: 15px 20px;
  }
  
  .question-content {
    font-size: 16px;
  }
}

/* 禁用状态的输入控件样式 */
:deep(.el-radio.is-disabled .el-radio__input) {
  cursor: not-allowed !important;
}

:deep(.el-checkbox.is-disabled .el-checkbox__input) {
  cursor: not-allowed !important;
}

:deep(.el-textarea.is-disabled .el-textarea__inner) {
  background-color: #f5f5f5 !important;
  cursor: not-allowed !important;
  color: #999 !important;
}
</style> 