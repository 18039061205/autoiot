<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createDeviceType,
  deleteDeviceType,
  fetchDeviceTypes,
  updateDeviceType,
  type DeviceTypeVO
} from '@/api/device'

const rows = ref<DeviceTypeVO[]>([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    rows.value = (await fetchDeviceTypes()).data
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = ''
  typeName.value = ''
  dialogVisible.value = true
}

function openEdit(row: DeviceTypeVO) {
  editingId.value = row.id
  typeName.value = row.deviceTypeName
  dialogVisible.value = true
}

const dialogVisible = ref(false)
const editingId = ref('')
const typeName = ref('')

async function saveType() {
  if (!typeName.value.trim()) {
    ElMessage.warning('请输入设备类型名称')
    return
  }
  try {
    if (editingId.value) {
      await updateDeviceType(editingId.value, typeName.value.trim())
    } else {
      await createDeviceType(typeName.value.trim())
    }
    dialogVisible.value = false
    ElMessage.success('保存成功')
    await load()
  } catch {
    // 错误信息由请求拦截器统一提示
  }
}

async function removeType(row: DeviceTypeVO) {
  try {
    await ElMessageBox.confirm(`是否删除设备类型「${row.deviceTypeName}」？`, '提示', { type: 'warning' })
    await deleteDeviceType(row.id)
    ElMessage.success('删除成功')
    await load()
  } catch {
    // 用户取消或请求失败
  }
}

onMounted(load)
</script>

<template>
  <div>
    <h2 class="page-title">设备类型</h2>
    <div class="card" style="padding: 16px">
      <div class="toolbar">
        <el-button type="primary" @click="openCreate">新增类型</el-button>
      </div>
      <el-table :data="rows" v-loading="loading" size="small" style="width: 100%">
        <el-table-column prop="deviceTypeName" label="设备类型名称" min-width="200" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="removeType(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑设备类型' : '新增设备类型'" width="420px">
      <el-input v-model="typeName" placeholder="请输入设备类型名称" />
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveType">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
