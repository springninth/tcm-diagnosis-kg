<template>
  <div class="patient-list-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="title">患者监测管理</span>
          <div class="header-actions">
            <el-button type="success" @click="syncFromDiagnosis" :loading="syncing">
              <el-icon><Refresh /></el-icon>
              同步接诊患者
            </el-button>
            <el-button type="primary" @click="showAddDialog">
              <el-icon><Plus /></el-icon>
              添加患者
            </el-button>
          </div>
        </div>
      </template>

      <el-table :data="patientList" v-loading="loading" border>
        <el-table-column prop="name" label="患者姓名" width="120" />
        <el-table-column prop="idCard" label="身份证号" width="180" />
        <el-table-column prop="phone" label="联系电话" width="130" />
        <el-table-column prop="lastCheckIn" label="最近打卡" width="150">
          <template #default="{ row }">
            {{ row.lastCheckIn || '今日未打卡' }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.hasCheckInToday ? 'success' : 'warning'">
              {{ row.hasCheckInToday ? '已打卡' : '未打卡' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="viewPatientData(row)">
              查看监测
            </el-button>
            <el-button type="info" link @click="viewCaseHistory(row)">
              历史医案
            </el-button>
            <el-button type="success" link @click="simulateCheckIn(row)">
              模拟打卡
            </el-button>
            <el-button type="warning" link @click="editPatient(row)">
              编辑
            </el-button>
            <el-button type="danger" link @click="deletePatient(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 添加/编辑患者对话框 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑患者' : '添加患者'" width="450px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="患者姓名" prop="name">
          <el-input v-model="form.name" placeholder="请输入患者姓名" />
        </el-form-item>
        <el-form-item label="身份证号" prop="idCard">
          <el-input v-model="form.idCard" placeholder="请输入身份证号" maxlength="18" />
        </el-form-item>
        <el-form-item label="联系电话" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入联系电话" maxlength="11" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="savePatient" :loading="saving">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { cloudDashboardApi } from '../api'
import type { FormInstance, FormRules } from 'element-plus'

const router = useRouter()

// 患者列表
const patientList = ref<any[]>([])
const loading = ref(false)
const syncing = ref(false)
const saving = ref(false)

// 对话框
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()
const currentEditId = ref('')

// 表单
const form = ref({
  name: '',
  idCard: '',
  phone: ''
})

// 表单验证规则
const rules: FormRules = {
  name: [{ required: true, message: '请输入患者姓名', trigger: 'blur' }],
  idCard: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    { pattern: /^\d{17}[\dX]$/, message: '身份证号格式不正确', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }
  ]
}

// 加载患者列表
const loadPatients = () => {
  loading.value = true
  try {
    const saved = localStorage.getItem('tcm_patients')
    if (saved) {
      patientList.value = JSON.parse(saved)
    } else {
      // 默认患者
      patientList.value = [
        { name: '张三', idCard: '110101199001011234', phone: '13800138001', hasCheckInToday: false },
        { name: '李四', idCard: '110101199002021234', phone: '13800138002', hasCheckInToday: false },
        { name: '王五', idCard: '110101199003031234', phone: '13800138003', hasCheckInToday: false }
      ]
      savePatients()
    }
  } finally {
    loading.value = false
  }
}

const savePatients = () => {
  localStorage.setItem('tcm_patients', JSON.stringify(patientList.value))
}

// 同步来自医师接诊的患者
const syncFromDiagnosis = async () => {
  syncing.value = true
  try {
    // 从诊断记录中获取患者
    const records = await cloudDashboardApi.getAllRecords()
    
    // 提取唯一的患者
    const patientMap = new Map()
    records.forEach((record: any) => {
      if (record.patientName && !patientMap.has(record.patientName)) {
        patientMap.set(record.patientName, {
          name: record.patientName,
          idCard: record.patientIdCard || `1101011990${String(Math.floor(Math.random() * 90) + 10).padStart(2, '0')}01${String(Math.floor(Math.random() * 9000) + 1000)}`,
          phone: record.patientPhone || `1380013${String(Math.floor(Math.random() * 9000) + 1000)}`,
          hasCheckInToday: false
        })
      }
    })
    
    // 合并到现有患者列表（不重复）
    const newPatients = Array.from(patientMap.values()).filter((p: any) => 
      !patientList.value.some((ep: any) => ep.name === p.name || ep.idCard === p.idCard)
    )
    
    if (newPatients.length > 0) {
      patientList.value.push(...newPatients)
      savePatients()
      ElMessage.success(`已同步 ${newPatients.length} 位患者`)
    } else {
      ElMessage.info('没有新患者需要同步')
    }
  } catch (error: any) {
    ElMessage.error('同步失败: ' + error.message)
  } finally {
    syncing.value = false
  }
}

// 显示添加对话框
const showAddDialog = () => {
  isEdit.value = false
  currentEditId.value = ''
  form.value = { name: '', idCard: '', phone: '' }
  dialogVisible.value = true
}

// 编辑患者
const editPatient = (row: any) => {
  isEdit.value = true
  currentEditId.value = row.idCard
  form.value = {
    name: row.name,
    idCard: row.idCard,
    phone: row.phone || ''
  }
  dialogVisible.value = true
}

// 保存患者
const savePatient = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate((valid) => {
    if (valid) {
      saving.value = true
      
      if (isEdit.value) {
        // 编辑
        const index = patientList.value.findIndex(p => p.idCard === currentEditId.value)
        if (index > -1) {
          patientList.value[index] = {
            ...patientList.value[index],
            name: form.value.name,
            idCard: form.value.idCard,
            phone: form.value.phone
          }
          ElMessage.success('修改成功')
        }
      } else {
        // 新增 - 检查重复
        if (patientList.value.some(p => p.idCard === form.value.idCard)) {
          ElMessage.error('该身份证号已存在')
          saving.value = false
          return
        }
        if (patientList.value.some(p => p.name === form.value.name)) {
          ElMessage.error('该患者姓名已存在')
          saving.value = false
          return
        }
        
        patientList.value.push({
          name: form.value.name,
          idCard: form.value.idCard,
          phone: form.value.phone,
          hasCheckInToday: false,
          lastCheckIn: null
        })
        ElMessage.success('添加成功')
      }
      
      savePatients()
      dialogVisible.value = false
      saving.value = false
    }
  })
}

// 删除患者
const deletePatient = async (row: any) => {
  try {
    await ElMessageBox.confirm(
      `确定删除患者 "${row.name}" 吗？`,
      '确认删除',
      { type: 'warning' }
    )
    
    const index = patientList.value.findIndex(p => p.idCard === row.idCard)
    if (index > -1) {
      patientList.value.splice(index, 1)
      savePatients()
      ElMessage.success('删除成功')
    }
  } catch {
    // 取消删除
  }
}

// 查看患者监测数据
const viewPatientData = (row: any) => {
  router.push({
    name: 'PatientMonitorDashboard',
    params: { patientName: row.name },
    query: { patientId: row.idCard }
  })
}

// 查看患者历史诊疗记录
const viewCaseHistory = (row: any) => {
  router.push({
    name: 'CaseHistory',
    params: { patientName: row.name },
    query: { patientId: row.idCard }
  })
}

// 模拟打卡
const simulateCheckIn = (row: any) => {
  const index = patientList.value.findIndex(p => p.idCard === row.idCard)
  if (index > -1) {
    patientList.value[index].hasCheckInToday = true
    patientList.value[index].lastCheckIn = new Date().toLocaleString('zh-CN')
    savePatients()
    ElMessage.success(`${row.name} 打卡成功`)
  }
}

onMounted(() => {
  loadPatients()
})
</script>

<style scoped>
.patient-list-page {
  max-width: 1200px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 12px;
}

.title {
  font-size: 16px;
  font-weight: 600;
}
</style>
