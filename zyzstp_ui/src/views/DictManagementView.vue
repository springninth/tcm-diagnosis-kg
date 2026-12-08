<template>
  <div class="page-container">
    <el-alert
      class="dict-explain"
      type="info"
      :closable="false"
      show-icon
      title="用于维护系统中的基础选项与分类，例如症状类型、证型分类、治疗方法和用户角色。"
    />

    <el-card>
      <template #header>
        <div class="card-header">
          <span>字典管理</span>
          <el-button type="primary" size="small" @click="handleAdd">
            <el-icon><Plus /></el-icon>
            新增字典
          </el-button>
        </div>
      </template>

      <!-- 字典列表 -->
      <el-table :data="dictList" v-loading="loading" style="width: 100%">
        <el-table-column type="index" width="50" />
        <el-table-column prop="code" label="字典编码" width="150" />
        <el-table-column prop="name" label="字典名称" width="150" />
        <el-table-column prop="description" label="描述" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-switch v-model="row.status" active-value="enabled" inactive-value="disabled" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" text @click="handleEdit(row)">编辑</el-button>
            <el-button type="success" size="small" text @click="manageItems(row)">管理项</el-button>
            <el-button type="danger" size="small" text @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新增/编辑字典对话框 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑字典' : '新增字典'" width="500px">
      <el-form :model="dictForm" label-width="80px">
        <el-form-item label="编码">
          <el-input v-model="dictForm.code" placeholder="请输入字典编码" />
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="dictForm.name" placeholder="请输入字典名称" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="dictForm.description" type="textarea" :rows="3" placeholder="请输入描述" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- 字典项管理对话框 -->
    <el-dialog v-model="itemsDialogVisible" title="字典项管理" width="600px">
      <el-table :data="currentDictItems" size="small">
        <el-table-column type="index" width="40" />
        <el-table-column prop="value" label="值" width="120" />
        <el-table-column prop="label" label="标签" />
        <el-table-column prop="sort" label="排序" width="70" />
        <el-table-column label="操作" width="100">
          <template #default="{ $index }">
            <el-button type="danger" size="small" text @click="removeItem($index)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="margin-top: 15px; display: flex; gap: 10px;">
        <el-input v-model="newItem.value" placeholder="值" style="width: 120px" />
        <el-input v-model="newItem.label" placeholder="标签" style="flex: 1" />
        <el-input-number v-model="newItem.sort" :min="0" style="width: 90px" />
        <el-button type="primary" @click="addItem">添加</el-button>
      </div>
      <template #footer>
        <el-button @click="itemsDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { dictApi, type DictType, type DictItem } from '../api/dict'

// 字典列表
const dictList = ref<DictType[]>([])
const loading = ref(false)

// 字典项数据
const currentDictItems = ref<DictItem[]>([])
const currentDict = ref<DictType | null>(null)

// 新增字典项
const newItem = reactive({ value: '', label: '', sort: 0 })

// 对话框
const dialogVisible = ref(false)
const itemsDialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const dictForm = reactive({
  id: 0,
  code: '',
  name: '',
  description: ''
})

// 加载字典列表
const loadDictList = async () => {
  loading.value = true
  try {
    const res = await dictApi.getTypes()
    dictList.value = res || []
  } catch (error) {
    ElMessage.error('加载字典列表失败')
  } finally {
    loading.value = false
  }
}

// 新增字典
const handleAdd = () => {
  isEdit.value = false
  dictForm.id = 0
  dictForm.code = ''
  dictForm.name = ''
  dictForm.description = ''
  dialogVisible.value = true
}

// 编辑字典
const handleEdit = (row: DictType) => {
  isEdit.value = true
  Object.assign(dictForm, row)
  dialogVisible.value = true
}

// 删除字典
const handleDelete = async (row: DictType) => {
  try {
    await ElMessageBox.confirm(`确定删除字典"${row.name}"吗？`, '确认删除')
    await dictApi.deleteType(row.id)
    ElMessage.success('删除成功')
    loadDictList()
  } catch {
    // 取消
  }
}

// 管理字典项
const manageItems = async (row: DictType) => {
  currentDict.value = row
  try {
    const res = await dictApi.getItems(row.code)
    currentDictItems.value = res || []
  } catch {
    currentDictItems.value = []
  }
  itemsDialogVisible.value = true
}

// 添加字典项
const addItem = async () => {
  if (!newItem.value || !newItem.label) {
    ElMessage.warning('请填写值和标签')
    return
  }
  if (!currentDict.value) return

  try {
    await dictApi.addItem({
      dictCode: currentDict.value.code,
      value: newItem.value,
      label: newItem.label,
      sort: newItem.sort || currentDictItems.value.length + 1
    })
    ElMessage.success('添加成功')
    newItem.value = ''
    newItem.label = ''
    newItem.sort = 0
    // 刷新列表
    const res = await dictApi.getItems(currentDict.value.code)
    currentDictItems.value = res || []
  } catch {
    ElMessage.error('添加失败')
  }
}

// 删除字典项
const removeItem = async (index: number) => {
  const item = currentDictItems.value[index]
  if (!item) return

  try {
    await dictApi.deleteItem(item.id)
    currentDictItems.value.splice(index, 1)
    ElMessage.success('删除成功')
  } catch {
    ElMessage.error('删除失败')
  }
}

// 提交字典
const handleSubmit = async () => {
  if (!dictForm.code || !dictForm.name) {
    ElMessage.warning('请填写编码和名称')
    return
  }
  submitting.value = true
  try {
    if (isEdit.value) {
      await dictApi.updateType(dictForm.id, {
        code: dictForm.code,
        name: dictForm.name,
        description: dictForm.description
      })
    } else {
      await dictApi.addType({
        code: dictForm.code,
        name: dictForm.name,
        description: dictForm.description,
        status: 'enabled'
      })
    }
    submitting.value = false
    dialogVisible.value = false
    ElMessage.success(isEdit.value ? '编辑成功' : '新增成功')
    loadDictList()
  } catch {
    submitting.value = false
    ElMessage.error('操作失败')
  }
}

onMounted(() => {
  loadDictList()
})
</script>

<style scoped>
.page-container {
  padding: 20px;
}
.dict-explain {
  margin-bottom: 16px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
