<template>
    <div class="ai-search-container">
        <div class="ai-search-header">
            <h1 class="page-title">
                <span class="title-icon">📸</span>
                AI 拍照搜题
                <span class="title-icon">🔍</span>
            </h1>
            <p class="page-subtitle">上传题目图片或输入问题，AI 将为您解答</p>
        </div>

        <el-card class="search-card" shadow="hover">
            <template #header>
                <div class="card-header">
                    <span class="card-title">🔍 搜题方式</span>
                    <div class="header-actions">
                        <el-button @click="goBack" size="small" class="back-button">
                            <el-icon>
                                <ArrowLeft />
                            </el-icon>
                            <span class="back-text">返回上一页</span>
                        </el-button>
                        <el-tabs v-model="activeTab" class="search-tabs" @tab-change="handleTabChange">
                            <el-tab-pane label="📷 拍照搜题" name="image"></el-tab-pane>
                            <el-tab-pane label="⌨️ 文字搜题" name="text"></el-tab-pane>
                        </el-tabs>
                    </div>
                </div>
            </template>

            <!-- 拍照搜题 -->
            <div v-if="activeTab === 'image'" class="search-content">
                <div class="image-search-container">
                    <div class="upload-section">
                        <el-upload class="image-uploader" drag :auto-upload="false" :show-file-list="false"
                            :on-change="handleImageUpload" accept="image/*">
                            <el-icon class="el-icon--upload">
                                <Camera />
                            </el-icon>
                            <div class="el-upload__text">
                                将题目图片拖到此处，或 <em>点击上传</em>
                            </div>
                            <template #tip>
                                <div class="el-upload__tip">
                                    支持 jpg/png/jpeg/bmp/webp 格式，建议清晰度较高的图片
                                </div>
                            </template>
                        </el-upload>
                    </div>

                    <div v-if="previewImage" class="preview-section">
                        <div class="preview-title">📋 图片预览</div>
                        <el-image :src="previewImage" class="preview-image" fit="contain"
                            :preview-src-list="[previewImage]" />
                    </div>

                    <!-- <div class="question-input-section">
                        <div class="input-label">💭 相关问题（可选）</div>
                        <el-input v-model="imageQuestion" type="textarea" :rows="3" placeholder="请输入相关问题（例如：这道题怎么解？）"
                            class="question-input" />
                    </div> -->

                    <div class="action-buttons">
                        <el-button type="primary" @click="submitImageSearch" :loading="searching"
                            :disabled="!uploadedFile" size="large" class="search-button">
                            <el-icon>
                                <Search />
                            </el-icon>
                            🚀 开始搜题
                        </el-button>
                        <el-button @click="clearImageSearch" size="large" class="clear-button">
                            <el-icon>
                                <Refresh />
                            </el-icon>
                            🧹 清空
                        </el-button>
                    </div>
                </div>
            </div>

            <!-- 文字搜题 -->
            <div v-else class="search-content">
                <div class="text-search-container">
                    <div class="text-input-section">
                        <div class="input-label">📝 输入问题</div>
                        <el-input v-model="textQuestion" type="textarea" :rows="5"
                            placeholder="请输入您要搜索的问题，例如：什么是牛顿第二定律？" class="text-question-input" />
                    </div>

                    <div class="action-buttons">
                        <el-button type="primary" @click="submitTextSearch" :loading="searching"
                            :disabled="!textQuestion.trim()" size="large" class="search-button">
                            <el-icon>
                                <Search />
                            </el-icon>
                            🚀 开始搜题
                        </el-button>
                        <el-button @click="clearTextSearch" size="large" class="clear-button">
                            <el-icon>
                                <Refresh />
                            </el-icon>
                            🧹 清空
                        </el-button>
                    </div>
                </div>
            </div>
        </el-card>

        <!-- 搜索结果 -->
        <el-card v-if="searchResult || streamingResult" class="result-card" shadow="hover">
            <template #header>
                <div class="card-header">
                    <span class="card-title">💡 搜索结果</span>
                    <el-button v-if="streamingResult" type="danger" size="small" @click="stopStreaming">
                        <el-icon>
                            <Close />
                        </el-icon>
                        ⛔ 停止生成
                    </el-button>
                </div>
            </template>

            <div class="result-content">
                <div v-if="searching && !streamingResult" class="loading-state">
                    <el-skeleton :rows="5" animated />
                </div>

                <div v-else-if="streamingResult" class="streaming-result">
                    <div v-if="isHtmlResult(streamingResult)" class="result-html" v-html="streamingResult"></div>
                    <div v-else class="result-text" v-html="formatResult(streamingResult)"></div>
                    <div class="streaming-indicator">
                        <el-icon class="typing-icon">
                            <Loading />
                        </el-icon>
                        <span>🤖 AI 正在思考中...</span>
                    </div>
                </div>

                <div v-else-if="searchResult" class="final-result">
                    <div v-if="isHtmlResult(searchResult)" class="result-html" v-html="searchResult"></div>
                    <div v-else class="result-text" v-html="formatResult(searchResult)"></div>
                </div>

                <div v-else class="empty-result">
                    <el-empty description="暂无搜索结果" />
                </div>
            </div>
        </el-card>
    </div>
</template>

<script setup>
    import { ref } from 'vue'
    import { useRouter } from 'vue-router'
    import { ElMessage, ElNotification } from 'element-plus'
    import { UploadFilled, Search, Refresh, Close, ArrowLeft, Loading, Camera } from '@element-plus/icons-vue'
    import request from '../utils/request'

    const router = useRouter()

    // 响应式数据
    const activeTab = ref('image')
    const searching = ref(false)
    const uploadedFile = ref(null)
    const previewImage = ref('')
    const imageQuestion = ref('')
    const textQuestion = ref('')
    const searchResult = ref('')
    const streamingResult = ref('')

    // 用于控制流式请求的控制器
    const abortController = ref(null)

    // 格式化结果文本
    const formatResult = (text) => {
        if (!text) return ''
        // 如果是完整的HTML文档，直接返回
        if (text.trim().startsWith('<!DOCTYPE html>') || text.includes('<html>')) {
            return text
        }
        // 否则处理为简单的文本格式
        return text.replace(/\n/g, '<br>')
    }

    // 判断是否为HTML格式结果
    const isHtmlResult = (text) => {
        if (!text) return false
        return text.trim().startsWith('<!DOCTYPE html>') || text.includes('<html>')
    }

    // 格式化时间
    const formatTime = (time) => {
        return new Date(time).toLocaleString('zh-CN')
    }

    // 处理标签页切换
    const handleTabChange = () => {
        clearImageSearch()
        clearTextSearch()
    }

    // 处理图片上传
    const handleImageUpload = (file) => {
        uploadedFile.value = file.raw
        previewImage.value = URL.createObjectURL(file.raw)
        return false
    }

    // 提交图片搜索
    const submitImageSearch = async () => {
        if (!uploadedFile.value) {
            ElMessage.warning('请先上传图片')
            return
        }

        // 创建一个新的 AbortController 用于控制请求
        abortController.value = new AbortController()

        searching.value = true
        searchResult.value = ''
        streamingResult.value = ''

        try {
            const formData = new FormData()
            formData.append('file', uploadedFile.value)
            formData.append('inputMsg', imageQuestion.value || '请解答这道题')

            // 发送请求并处理流式响应
            const response = await fetch('http://localhost:8080/api/photo-search/imageToText', {
                method: 'POST',
                body: formData,
                signal: abortController.value.signal  // 将信号传递给 fetch 请求
            })

            if (!response.ok) {
                throw new Error(`HTTP error! status: ${response.status}`)
            }

            const reader = response.body.getReader()
            const decoder = new TextDecoder('utf-8')
            let result = ''

            while (true) {
                // 检查是否已取消请求
                if (abortController.value.signal.aborted) {
                    break
                }

                const { done, value } = await reader.read()
                if (done) break

                const chunk = decoder.decode(value, { stream: true })
                result += chunk
                streamingResult.value = result

                // 滚动到底部
                setTimeout(() => {
                    const resultElement = document.querySelector('.result-content')
                    if (resultElement) {
                        resultElement.scrollTop = resultElement.scrollHeight
                    }
                }, 0)
            }

            // 如果没有被中断，则设置最终结果
            if (!abortController.value.signal.aborted) {
                searchResult.value = result
                streamingResult.value = ''

                ElNotification.success({
                    title: '搜题成功',
                    message: '已找到相关解答',
                    duration: 3000
                })
            }
        } catch (error) {
            // 忽略取消请求的错误
            if (error.name === 'AbortError') {
                ElMessage.info('已停止生成')
                searchResult.value = streamingResult.value
                streamingResult.value = ''
                return
            }

            console.error('搜索失败:', error)
            ElMessage.error('搜索失败: ' + error.message)
        } finally {
            searching.value = false
            abortController.value = null
        }
    }

    // 提交文字搜索
    const submitTextSearch = async () => {
        if (!textQuestion.value.trim()) {
            ElMessage.warning('请输入要搜索的问题')
            return
        }

        // 创建一个新的 AbortController 用于控制请求
        abortController.value = new AbortController()

        searching.value = true
        searchResult.value = ''
        streamingResult.value = ''

        try {
            // 发送请求并处理流式响应
            const response = await fetch(`http://localhost:8080/api/photo-search/textToText?msg=${encodeURIComponent(textQuestion.value)}`, {
                signal: abortController.value.signal  // 将信号传递给 fetch 请求
            })

            if (!response.ok) {
                throw new Error(`HTTP error! status: ${response.status}`)
            }

            const reader = response.body.getReader()
            const decoder = new TextDecoder('utf-8')
            let result = ''

            while (true) {
                // 检查是否已取消请求
                if (abortController.value.signal.aborted) {
                    break
                }

                const { done, value } = await reader.read()
                if (done) break

                const chunk = decoder.decode(value, { stream: true })
                result += chunk
                streamingResult.value = result

                // 滚动到底部
                setTimeout(() => {
                    const resultElement = document.querySelector('.result-content')
                    if (resultElement) {
                        resultElement.scrollTop = resultElement.scrollHeight
                    }
                }, 0)
            }

            // 如果没有被中断，则设置最终结果
            if (!abortController.value.signal.aborted) {
                searchResult.value = result
                streamingResult.value = ''

                ElNotification.success({
                    title: '搜题成功',
                    message: '已找到相关解答',
                    duration: 3000
                })
            }
        } catch (error) {
            // 忽略取消请求的错误
            if (error.name === 'AbortError') {
                ElMessage.info('已停止生成')
                searchResult.value = streamingResult.value
                streamingResult.value = ''
                return
            }

            console.error('搜索失败:', error)
            ElMessage.error('搜索失败: ' + error.message)
        } finally {
            searching.value = false
            abortController.value = null
        }
    }

    // 停止流式传输
    const stopStreaming = () => {
        if (abortController.value) {
            abortController.value.abort()
        }
    }

    // 清空图片搜索
    const clearImageSearch = () => {
        // 如果正在搜索，先停止
        if (searching.value && abortController.value) {
            abortController.value.abort()
        }

        uploadedFile.value = null
        previewImage.value = ''
        imageQuestion.value = ''
    }

    // 清空文字搜索
    const clearTextSearch = () => {
        // 如果正在搜索，先停止
        if (searching.value && abortController.value) {
            abortController.value.abort()
        }

        textQuestion.value = ''
    }

    const goBack = () => {
        router.go(-1)
    }
</script>

<style scoped>
    .ai-search-container {
        max-width: 1200px;
        margin: 0 auto;
        padding: 20px;
    }

    /* 页面头部 */
    .ai-search-header {
        text-align: center;
        margin-bottom: 30px;
        padding: 30px 20px;
        background: linear-gradient(135deg, #ffafbd 0%, #ffc3a0 100%);
        border-radius: 12px;
        box-shadow: 0 4px 20px rgba(255, 175, 189, 0.3);
        color: #6b4a5a;
    }

    .page-title {
        font-size: 2.5rem;
        font-weight: 700;
        margin-bottom: 15px;
        display: flex;
        align-items: center;
        justify-content: center;
        gap: 15px;
        color: #6b4a5a;
    }

    .title-icon {
        font-size: 2.2rem;
        animation: bounce 2s infinite;
        filter: drop-shadow(2px 2px 2px rgba(0, 0, 0, 0.1));
    }

    .page-subtitle {
        font-size: 1.2rem;
        margin: 0;
        opacity: 0.9;
    }

    /* 搜索卡片 */
    .search-card {
        margin-bottom: 25px;
        border-radius: 12px;
        box-shadow: 0 6px 24px rgba(0, 0, 0, 0.12);
        border: none;
    }

    .card-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        flex-wrap: wrap;
        gap: 15px;
        padding: 20px;
    }

    .card-title {
        font-size: 1.4rem;
        font-weight: 600;
        color: #6b4a5a;
        display: flex;
        align-items: center;
        gap: 10px;
    }

    .header-actions {
        display: flex;
        align-items: center;
        gap: 20px;
    }

    .back-button {
        padding: 8px 16px;
        border-radius: 6px;
        font-weight: 500;
        display: flex;
        align-items: center;
        gap: 6px;
        background: #fff0f5;
        border: 1px solid #ffb6c1;
        color: #6b4a5a;
        transition: all 0.3s ease;
    }

    .back-button:hover {
        background: #ffe0f0;
        border-color: #ff6b9c;
        color: #ff6b9c;
        transform: translateY(-1px);
        box-shadow: 0 2px 8px rgba(255, 107, 156, 0.2);
    }

    .search-tabs {
        margin: 0;
    }

    .search-tabs :deep(.el-tabs__nav-wrap)::after {
        display: none;
    }

    .search-tabs :deep(.el-tabs__item) {
        font-size: 1rem;
        font-weight: 500;
        padding: 0 20px;
    }

    /* 搜索内容 */
    .search-content {
        padding: 30px;
    }

    /* 图片搜索 */
    .image-search-container {
        display: flex;
        flex-direction: column;
        gap: 25px;
    }

    .upload-section {
        width: 100%;
    }

    .image-uploader :deep(.el-upload) {
        width: 100%;
    }

    .image-uploader :deep(.el-upload-dragger) {
        width: 100%;
        padding: 50px 20px;
        border-radius: 12px;
        border: 2px dashed #ffb6c1;
        transition: all 0.3s ease;
        background: #fff9f9;
    }

    .image-uploader :deep(.el-upload-dragger):hover {
        border-color: #ff6b9c;
        background-color: #fff0f5;
    }

    .image-uploader :deep(.el-upload-dragger.is-dragover) {
        background-color: #ffb6c1;
        border-color: #ff6b9c;
        color: white;
    }

    .el-icon--upload {
        font-size: 4rem;
        color: #ff6b9c;
        margin-bottom: 15px;
    }

    .image-uploader :deep(.el-upload-dragger.is-dragover) .el-icon--upload {
        color: white;
    }

    .el-upload__text {
        font-size: 1.2rem;
        margin-bottom: 10px;
        color: #6b4a5a;
    }

    .el-upload__tip {
        font-size: 0.95rem;
        color: #999;
    }

    .preview-section {
        display: flex;
        flex-direction: column;
        gap: 15px;
    }

    .preview-title {
        font-weight: 600;
        color: #333;
        font-size: 1.1rem;
        display: flex;
        align-items: center;
        gap: 8px;
    }

    .preview-image {
        max-width: 100%;
        max-height: 350px;
        border-radius: 8px;
        border: 1px solid #ebeef5;
        box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
    }

    .question-input-section {
        width: 100%;
    }

    .input-label {
        font-weight: 600;
        color: #333;
        margin-bottom: 10px;
        font-size: 1.1rem;
        display: flex;
        align-items: center;
        gap: 8px;
    }

    .question-input :deep(.el-textarea__inner) {
        font-size: 1rem;
        border-radius: 8px;
        padding: 15px;
    }

    /* 文字搜索 */
    .text-search-container {
        display: flex;
        flex-direction: column;
        gap: 25px;
    }

    .text-input-section {
        width: 100%;
    }

    .text-question-input :deep(.el-textarea__inner) {
        font-size: 1rem;
        border-radius: 8px;
        padding: 15px;
    }

    /* 操作按钮 */
    .action-buttons {
        display: flex;
        justify-content: center;
        gap: 25px;
        margin-top: 20px;
    }

    .search-button {
        padding: 14px 35px;
        font-size: 1.1rem;
        border-radius: 8px;
        font-weight: 500;
        background: linear-gradient(135deg, #ffb6c1, #ff6b9c);
        border: none;
        display: flex;
        align-items: center;
        gap: 8px;
        color: white;

    }

    .search-button:hover {
        background: linear-gradient(135deg, #ff6b9c, #ff2d7a);
        transform: translateY(-2px);
        box-shadow: 0 4px 15px rgba(255, 107, 156, 0.4);
        transition: all 0.3s ease;
    }

    .clear-button {
        margin: 0%;
        padding: 14px 35px;
        font-size: 1.1rem;
        border-radius: 8px;
        font-weight: 500;
        display: flex;
        align-items: center;
        gap: 8px;
        background: #f8f0f5;
        border: 1px solid #e0c6d1;
        color: #6b4a5a;
    }

    .clear-button:hover {
        background: #f0e0ea;
        border-color: #d0a6b0;
        transform: translateY(-2px);
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
        transition: all 0.3s ease;
    }

    /* 结果卡片 */
    .result-card {
        margin-bottom: 25px;
        border-radius: 12px;
        box-shadow: 0 6px 24px rgba(0, 0, 0, 0.12);
        border: none;
    }

    .result-content {
        min-height: 200px;
        overflow-y: visible;
        padding: 0;
        background: #fafafa;
        border-radius: 8px;
    }

    .result-content :deep(.container) {
        margin: 0 !important;
        box-shadow: none !important;
    }

    .result-text {
        line-height: 1.8;
        font-size: 1.1rem;
        color: #333;
        white-space: pre-wrap;
        padding: 25px;


    }

    .result-html {
        padding: 0;
        background: white;
        display: flex;
        justify-content: center;
        align-items: center;
    }

    .streaming-indicator {
        display: flex;
        align-items: center;
        gap: 12px;
        margin: 20px 25px;
        padding: 15px;
        color: #ff6b9c;
        font-weight: 500;
        background: #fff0f5;
        border-radius: 8px;
        font-size: 1.1rem;
    }

    .streaming-indicator:not(.result-html + &) {
        /* 只有在非HTML结果时才显示流式指示器 */
        display: flex;
    }

    .typing-icon {
        animation: spin 1s linear infinite;
    }

    .loading-state {
        padding: 30px;
    }

    .final-result {
        animation: fadeIn 0.5s ease-in;
    }

    .empty-result {
        display: flex;
        align-items: center;
        justify-content: center;
        min-height: 300px;
    }

    /* 动画 */
    @keyframes bounce {

        0%,
        100% {
            transform: translateY(0);
        }

        50% {
            transform: translateY(-10px);
        }
    }

    @keyframes spin {
        from {
            transform: rotate(0deg);
        }

        to {
            transform: rotate(360deg);
        }
    }

    @keyframes fadeIn {
        from {
            opacity: 0;
            transform: translateY(10px);
        }

        to {
            opacity: 1;
            transform: translateY(0);
        }
    }

    /* 响应式设计 */
    @media (max-width: 768px) {
        .ai-search-container {
            padding: 15px;
        }

        .ai-search-header {
            padding: 20px 15px;
            margin-bottom: 20px;
        }

        .page-title {
            font-size: 2rem;
        }

        .title-icon {
            font-size: 1.8rem;
        }

        .page-subtitle {
            font-size: 1.1rem;
        }

        .card-header {
            flex-direction: column;
            align-items: flex-start;
            padding: 15px;
        }

        .header-actions {
            width: 100%;
            justify-content: space-between;
        }

        .search-tabs {
            margin-left: 0;
        }

        .search-content {
            padding: 20px 15px;
        }

        .action-buttons {
            flex-direction: column;
            gap: 15px;
        }

        .search-button,
        .clear-button {
            width: 100%;
            padding: 16px;
            justify-content: center;
        }

        .result-content {
            padding: 15px;
        }

        .result-text {
            padding: 15px;
        }

        .streaming-indicator {
            margin: 15px;
            padding: 12px;
            font-size: 1rem;
        }
    }

    @media (max-width: 480px) {
        .ai-search-header {
            padding: 15px 10px;
        }

        .page-title {
            font-size: 1.8rem;
            gap: 10px;
        }

        .title-icon {
            font-size: 1.5rem;
        }

        .page-subtitle {
            font-size: 1rem;
        }

        .card-title {
            font-size: 1.2rem;
        }

        .search-content {
            padding: 15px 10px;
        }

        .el-icon--upload {
            font-size: 3rem;
        }

        .el-upload__text {
            font-size: 1.1rem;
        }

        .input-label,
        .preview-title {
            font-size: 1rem;
        }

        .question-input :deep(.el-textarea__inner),
        .text-question-input :deep(.el-textarea__inner) {
            padding: 12px;
        }

        .back-text {
            display: none;
        }

    }

    .search-tabs :deep(.el-tabs__item.is-active) {
        color: #ff6b9c;
    }

    .search-tabs :deep(.el-tabs__active-bar) {
        background-color: #ff6b9c;
    }
</style>