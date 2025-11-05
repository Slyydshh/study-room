<template>
  <div class="user-manage-container">
    <div class="search-bar">
      <el-row :gutter="20">
        <el-col :span="6">
          <el-input v-model="searchForm.keyword" placeholder="搜索用户名或真实姓名" clearable @input="handleSearch">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
        </el-col>
        <el-col :span="4">
          <el-select v-model="searchForm.role" placeholder="选择角色" clearable @change="handleSearch">
            <el-option label="学生" value="student" />
            <el-option label="教师" value="teacher" />
            <el-option label="管理员" value="admin" />
          </el-select>
        </el-col>
        <el-col :span="4">
          <el-select v-model="searchForm.status" placeholder="选择状态" clearable @change="handleSearch">
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-col>
        <el-col :span="6">
          <el-button type="primary" @click="handleSearch" icon="Search" plain>搜索</el-button>
          <el-button @click="resetSearch" icon="Refresh" plain>重置</el-button>
        </el-col>
      </el-row>
    </div>

    <div class="user-list">
      <el-table :data="userList" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户名" width="150" />
        <el-table-column prop="realName" label="真实姓名" width="150" />
        <el-table-column label="角色" width="100">
          <template #default="scope">
            <el-tag :type="getRoleType(scope.row.role)">{{ getRoleText(scope.row.role) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
              {{ scope.row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="scope">
            <el-button size="small" @click="editUser(scope.row)" icon="Edit" plain>编辑</el-button>
            <el-button 
              size="small" 
              :type="scope.row.status === 1 ? 'warning' : 'success'"
              @click="toggleUserStatus(scope.row)" plain
            >
              {{ scope.row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button size="small" type="danger" @click="deleteUser(scope.row)" icon="Delete" plain>删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination">
        <el-pagination
          v-model:current-page="pagination.current"
          v-model:page-size="pagination.size"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </div>

    <!-- 编辑用户对话框 -->
    <el-dialog v-model="editDialogVisible" title="编辑用户" width="500px">
      <el-form :model="editForm" :rules="editRules" ref="editFormRef" label-width="100px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="editForm.username" disabled />
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="editForm.realName" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="editForm.role" placeholder="请选择角色">
            <el-option label="学生" value="student" />
            <el-option label="教师" value="teacher" />
            <el-option label="管理员" value="admin" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false" plain>取消</el-button>
        <el-button type="primary" @click="handleUpdate" :loading="updating" plain>确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import request from '../utils/request'

const searchForm = reactive({ keyword: '', role: '', status: '' })
const userList = ref([])
const loading = ref(false)
const pagination = reactive({ current: 1, size: 10, total: 0 })

// 编辑相关
const editDialogVisible = ref(false)
const editFormRef = ref()
const updating = ref(false)
const editForm = reactive({ id: '', username: '', realName: '', role: '' })
const editRules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

const getRoleType = (role) => {
  const typeMap = {
    'admin': 'danger',
    'teacher': 'warning',
    'student': 'success'
  }
  return typeMap[role] || 'info'
}

const getRoleText = (role) => {
  const textMap = {
    'admin': '管理员',
    'teacher': '教师',
    'student': '学生'
  }
  return textMap[role] || role
}

const getUserList = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/user/list', {
      params: {
        page: pagination.current,
        size: pagination.size,
        keyword: searchForm.keyword,
        role: searchForm.role,
        status: searchForm.status
      }
    })
    
    // 添加详细的调试信息
    console.log('API响应:', res)
    console.log('res.data:', res.data)
    console.log('res.data.data:', res.data?.data)
    console.log('res.data.data.records:', res.data?.data?.records)
    
    // 确保数据结构存在
    const data = res.data || { records: [], total: 0 }
    
    // 处理用户列表
    userList.value = data.records.map(user => ({
      ...user,
      status: user.status === 'active' ? 1 : 0
    }))
    pagination.total = data.total || 0
  } catch (error) {
    console.error('获取用户列表失败：', error)
    ElMessage.error('获取用户列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  getUserList()
}

const resetSearch = () => {
  Object.assign(searchForm, { keyword: '', role: '', status: '' })
  handleSearch()
}

const handleSizeChange = (size) => {
  pagination.size = size
  getUserList()
}

const handleCurrentChange = (current) => {
  pagination.current = current
  getUserList()
}

const editUser = (user) => {
  Object.assign(editForm, user)
  editDialogVisible.value = true
}

const handleUpdate = async () => {
  if (!editFormRef.value) return
  await editFormRef.value.validate(async (valid) => {
    if (valid) {
      updating.value = true
      try {
        await request.put(`/api/user/update-user/${editForm.id}`, {
          realName: editForm.realName,
          role: editForm.role
        })
        ElMessage.success('更新成功')
        editDialogVisible.value = false
        getUserList()
      } catch (error) {
        console.error('更新失败：', error)
        ElMessage.error('更新失败')
      } finally {
        updating.value = false
      }
    }
  })
}
const toggleUserStatus = async (user) => {
  try {
    await ElMessageBox.confirm(
      `确定要${user.status === 1 ? '禁用' : '启用'}用户"${user.username}"吗？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    // 根据当前状态决定新的状态值
    const newStatus = user.status === 1 ? 'inactive' : 'active'
    
    await request.put(`/api/user/update-user/${user.id}`, {
      status: newStatus
    })
    
    ElMessage.success(`${user.status === 1 ? '禁用' : '启用'}成功`)
    getUserList()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('操作失败：', error)
      ElMessage.error('操作失败')
    }
  }
}

const deleteUser = async (user) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除用户"${user.username}"吗？删除后无法恢复！`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await request.delete(`/api/user/delete-user/${user.id}`)
    
    ElMessage.success('删除成功')
    getUserList()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败：', error)
      ElMessage.error('删除失败')
    }
  }
}
const getStatusText = (status) => {
  return status === 1 ? '正常' : '禁用'
}

const getStatusValue = (status) => {
  return status === 1 ? 'active' : 'inactive'
}
onMounted(() => {
  getUserList()
})
</script>

<style scoped>
.user-manage-container {
  padding: 20px;
  background: white;
  border-radius: 8px;
}

.search-bar {
  margin-bottom: 20px;
  padding: 20px;
  background: #f8f9fa;
  border-radius: 8px;
}

.user-list {
  background: white;
  border-radius: 8px;
  padding: 20px;
}

.pagination {
  margin-top: 20px;
  text-align: right;
}
</style>