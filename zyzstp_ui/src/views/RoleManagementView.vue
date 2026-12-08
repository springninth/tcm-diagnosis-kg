<template>
  <div class="role-page">
    <section class="page-head">
      <div>
        <p>系统管理</p>
        <h1>角色权限分级</h1>
        <span>用于说明不同身份在平台中的功能边界，后端登录会返回角色，前端路由和菜单按角色挂载。</span>
      </div>
      <el-button type="primary" v-if="userStore.isAdmin" @click="openAddDialog">新增角色</el-button>
    </section>

    <section class="role-grid">
      <div v-for="role in roles" :key="role.roleCode" class="role-card">
        <el-tag :type="role.type" effect="dark">{{ role.roleCode }}</el-tag>
        <h2>{{ role.roleName }}</h2>
        <p>{{ role.description }}</p>
      </div>
    </section>

    <el-card shadow="never">
      <template #header>权限矩阵</template>
      <el-table :data="permissionRows" border>
        <el-table-column prop="module" label="功能模块" width="160" />
        <el-table-column prop="admin" label="管理员 ADMIN" align="center">
          <template #default="{ row }"><el-tag :type="row.admin ? 'success' : 'info'">{{ row.admin ? '可访问' : '无权限' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="doctor" label="医生 DOCTOR" align="center">
          <template #default="{ row }"><el-tag :type="row.doctor ? 'success' : 'info'">{{ row.doctor ? '可访问' : '无权限' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="teacher" label="教师 TEACHER" align="center">
          <template #default="{ row }"><el-tag :type="row.teacher ? 'success' : 'info'">{{ row.teacher ? '可访问' : '无权限' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="student" label="学生 STUDENT" align="center">
          <template #default="{ row }"><el-tag :type="row.student ? 'success' : 'info'">{{ row.student ? '可访问' : '无权限' }}</el-tag></template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card class="account-card" shadow="never">
      <template #header>演示账号</template>
      <el-table :data="accounts" border>
        <el-table-column prop="role" label="角色" width="130" />
        <el-table-column prop="username" label="账号" width="140" />
        <el-table-column prop="password" label="密码" width="140" />
        <el-table-column prop="entry" label="登录后重点入口" />
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑角色' : '新增角色'" width="460px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="90px">
        <el-form-item label="角色编码" prop="roleCode">
          <el-input v-model="form.roleCode" placeholder="如 RESEARCHER" :disabled="isEdit" />
        </el-form-item>
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" placeholder="请输入角色名称" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入角色说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRole">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { useUserStore } from '../stores/user'

const userStore = useUserStore()

interface RoleItem {
  roleCode: string
  roleName: string
  description: string
  type: 'danger' | 'success' | 'warning' | 'info' | 'primary'
}

const roles = ref<RoleItem[]>([
  { roleCode: 'ADMIN', roleName: '系统管理员', description: '拥有工作台、临床诊疗、教学实训、系统管理和运营大屏权限。', type: 'danger' },
  { roleCode: 'DOCTOR', roleName: '临床医生', description: '负责智能接诊、患者监测和历史医案沉淀，不进入系统管理。', type: 'success' },
  { roleCode: 'TEACHER', roleName: '带教教师', description: '负责题库维护、病例发布、考试组建和考试复盘，不管理用户角色。', type: 'warning' },
  { roleCode: 'STUDENT', roleName: '医学生', description: '只进入教学实训、虚拟诊室、考试复盘和个人学习入口。', type: 'info' }
])

const permissionRows = [
  { module: '首页工作台', admin: true, doctor: true, teacher: true, student: true },
  { module: '数据大盘', admin: true, doctor: true, teacher: true, student: true },
  { module: '运营大屏', admin: true, doctor: false, teacher: false, student: false },
  { module: '智能接诊', admin: true, doctor: true, teacher: false, student: false },
  { module: '患者监测', admin: true, doctor: true, teacher: false, student: false },
  { module: '历史医案', admin: true, doctor: true, teacher: false, student: false },
  { module: '虚拟诊室', admin: true, doctor: false, teacher: true, student: true },
  { module: '考试复盘', admin: true, doctor: false, teacher: true, student: true },
  { module: '题库管理', admin: true, doctor: false, teacher: true, student: false },
  { module: '用户/角色管理', admin: true, doctor: false, teacher: false, student: false }
]

const accounts = [
  { role: '管理员', username: 'admin', password: 'admin123', entry: '运营大屏、用户角色、全模块演示' },
  { role: '医生', username: 'doctor', password: 'doctor123', entry: '智能接诊、患者监测、历史医案' },
  { role: '教师', username: 'teacher', password: 'teacher123', entry: '题库管理、虚拟诊室、考试复盘' },
  { role: '学生', username: 'student', password: 'student123', entry: '虚拟诊室训练、考试复盘、我的学习' }
]

const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<RoleItem>({
  roleCode: '',
  roleName: '',
  description: '',
  type: 'primary'
})

const rules: FormRules = {
  roleCode: [
    { required: true, message: '请输入角色编码', trigger: 'blur' },
    { pattern: /^[A-Z_]+$/, message: '角色编码只能使用大写字母和下划线', trigger: 'blur' }
  ],
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  description: [{ required: true, message: '请输入角色描述', trigger: 'blur' }]
}

const openAddDialog = () => {
  isEdit.value = false
  Object.assign(form, { roleCode: '', roleName: '', description: '', type: 'primary' })
  dialogVisible.value = true
}

const saveRole = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (roles.value.some(role => role.roleCode === form.roleCode)) {
    ElMessage.warning('角色编码已存在')
    return
  }
  roles.value.push({ ...form })
  ElMessage.success('角色已新增')
  dialogVisible.value = false
}
</script>

<style scoped>
.role-page {
  max-width: 1360px;
  margin: 0 auto;
}

.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.page-head p {
  margin: 0 0 6px;
  color: #1a6e4a;
  font-weight: 700;
}

.page-head h1 {
  margin: 0 0 6px;
  font-size: 24px;
}

.page-head span {
  color: #606266;
}

.role-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.role-card {
  min-height: 156px;
  padding: 18px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  background: #fff;
}

.role-card h2 {
  margin: 12px 0 8px;
  font-size: 18px;
}

.role-card p {
  margin: 0;
  color: #606266;
  line-height: 1.6;
}

.account-card {
  margin-top: 16px;
}

@media (max-width: 1000px) {
  .role-grid {
    grid-template-columns: 1fr;
  }

  .page-head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
