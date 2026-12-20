<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createDeviceType,
  deleteDeviceType,
  fetchDeviceTypes,
  updateDeviceType,
  type DeviceTypeVO
} from '@/api/device'
import PageHeader from '@/components/PageHeader.vue'

const rows = ref<DeviceTypeVO[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const editingId = ref('')
const typeName = ref('')

const typeCountLabel = computed(() => String(rows.value.length).padStart(2, '0'))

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
    <PageHeader
      eyebrow="DEVICE TAXONOMY"
      title="设备类型"
      description="用清晰、统一的分类组织设备资产，让每一台设备都有准确的身份。"
    >
      <el-button type="primary" class="pill-primary" @click="openCreate">
        <el-icon><Plus /></el-icon>
        新增类型
      </el-button>
    </PageHeader>

    <section class="taxonomy-banner">
      <div>
        <span class="taxonomy-count">{{ typeCountLabel }}</span>
        <span><strong>种设备类型</strong><small>已纳入统一分类体系</small></span>
      </div>
      <div class="taxonomy-note">
        <el-icon><CircleCheck /></el-icon>
        类型改名会自动同步到现有设备
      </div>
    </section>

    <div v-loading="loading" class="type-grid">
      <article v-for="(row, index) in rows" :key="row.id" class="type-card">
        <div class="type-card-top">
          <span class="type-index">{{ String(index + 1).padStart(2, '0') }}</span>
          <div class="type-actions">
            <button type="button" aria-label="编辑类型" @click="openEdit(row)">
              <el-icon><EditPen /></el-icon>
            </button>
            <button class="danger" type="button" aria-label="删除类型" @click="removeType(row)">
              <el-icon><Delete /></el-icon>
            </button>
          </div>
        </div>
        <span class="type-glyph">
          <el-icon><Cpu /></el-icon>
        </span>
        <div class="type-card-copy">
          <small>DEVICE CLASS</small>
          <h3>{{ row.deviceTypeName }}</h3>
          <p>可关联项目设备并保持分类同步</p>
        </div>
        <div class="type-card-line"></div>
      </article>

      <button class="type-add-card" type="button" @click="openCreate">
        <span><el-icon><Plus /></el-icon></span>
        <strong>创建新的设备类型</strong>
        <small>让设备归档更有序</small>
      </button>
    </div>

    <div v-if="!loading && !rows.length" class="surface-panel empty-access">
      <el-empty description="还没有设备类型，创建第一个分类开始管理" />
    </div>

    <el-dialog
      v-model="dialogVisible"
      class="sleek-dialog"
      :title="editingId ? '编辑设备类型' : '新增设备类型'"
      width="440px"
    >
      <div class="dialog-intro">
        <span class="dialog-icon"><el-icon><Cpu /></el-icon></span>
        <p>设备类型用于统一描述接入设备的类别，名称在系统内保持唯一。</p>
      </div>
      <el-input
        v-model="typeName"
        size="large"
        maxlength="100"
        show-word-limit
        placeholder="例如：温湿度传感器"
      />
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveType">保存类型</el-button>
      </template>
    </el-dialog>
  </div>
</template>
