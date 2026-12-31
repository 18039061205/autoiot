<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { fetchDictItems, type DictItemVO } from '@/api/dict'
import {
  bindDevice,
  changeDeviceStatus,
  createDevice,
  deleteDevice,
  fetchDeviceTypes,
  fetchDevices,
  fetchUnboundDevices,
  unbindDevice,
  updateDevice,
  type DeviceOptionVO,
  type DeviceQuery,
  type DeviceSaveDTO,
  type DeviceTypeVO,
  type DeviceVO
} from '@/api/device'
import { fetchProjectOptions, type ProjectOptionVO } from '@/api/project'
import PageHeader from '@/components/PageHeader.vue'

const userStore = useUserStore()
const route = useRoute()
const router = useRouter()
const routeProjectId = computed(() => route.params.projectId as string | undefined)
const MAC_PATTERN = /^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$/

const query = reactive<DeviceQuery>({
  projectId: localStorage.getItem('autoiot_project_id') || undefined,
  deviceTypeId: undefined,
  deviceStatus: undefined,
  deviceSn: '',
  pageNum: 1,
  pageSize: 10
})
const rows = ref<DeviceVO[]>([])
const total = ref(0)
const loading = ref(false)
const typeOptions = ref<DeviceTypeVO[]>([])
const statusOptions = ref<DictItemVO[]>([])
const projectOptions = ref<ProjectOptionVO[]>([])
const currentProjectRole = computed(() =>
  projectOptions.value.find((item) => item.id === query.projectId)?.projectRole
)
const canManageProject = computed(() =>
  userStore.isAdmin || currentProjectRole.value === 1
)

const dialogVisible = ref(false)
const editing = ref(false)
const editingId = ref('')
const form = reactive<DeviceSaveDTO & { deviceSn?: string }>({
  deviceTypeId: '',
  deviceMac: '',
  deviceStatus: 1,
  deviceProjectId: undefined,
  projectRemark: '',
  deviceSn: ''
})
const formRef = ref<FormInstance>()

const rules: FormRules = {
  deviceTypeId: [{ required: true, message: '请选择设备类型', trigger: 'change' }],
  deviceMac: [
    { required: true, message: '请输入MAC地址', trigger: 'blur' },
    { pattern: MAC_PATTERN, message: 'MAC地址格式不正确', trigger: 'blur' }
  ],
  deviceStatus: [{ required: true, message: '请选择设备状态', trigger: 'change' }],
  projectRemark: [{ max: 200, message: '设备项目备注最多200字', trigger: 'blur' }]
}

async function load() {
  if (routeProjectId.value) {
    query.projectId = routeProjectId.value
    localStorage.setItem('autoiot_project_id', routeProjectId.value)
  }
  loading.value = true
  try {
    const [list, types, status, projects] = await Promise.all([
      fetchDevices(query),
      fetchDeviceTypes(),
      fetchDictItems('device_status'),
      fetchProjectOptions()
    ])
    rows.value = list.data.records
    total.value = list.data.total
    typeOptions.value = types.data
    statusOptions.value = status.data
    projectOptions.value = projects.data
    if (!userStore.isAdmin && projectOptions.value.length > 0) {
      const exists = projectOptions.value.some((item) => item.id === query.projectId)
      if (!exists) {
        query.projectId = projectOptions.value[0]?.id
        localStorage.setItem('autoiot_project_id', query.projectId ?? '')
      }
    }
  } finally {
    loading.value = false
  }
}

function onProjectChange(projectId: string | undefined) {
  query.projectId = projectId
  query.pageNum = 1
  if (projectId) {
    localStorage.setItem('autoiot_project_id', projectId)
  } else {
    localStorage.removeItem('autoiot_project_id')
  }
  void load()
}

function resetQuery() {
  query.deviceTypeId = undefined
  query.deviceStatus = undefined
  query.deviceSn = ''
  query.pageNum = 1
  void load()
}

function onSizeChange(size: number) {
  query.pageSize = size
  query.pageNum = 1
  void load()
}

function onPageChange(page: number) {
  query.pageNum = page
  void load()
}

function openCreate() {
  editing.value = false
  editingId.value = ''
  Object.assign(form, {
    deviceTypeId: '',
    deviceMac: '',
    deviceStatus: 1,
    deviceProjectId: query.projectId || undefined,
    projectRemark: '',
    deviceSn: ''
  })
  dialogVisible.value = true
  void Promise.resolve().then(() => formRef.value?.clearValidate())
}

function openEdit(row: DeviceVO) {
  editing.value = true
  editingId.value = row.id
  Object.assign(form, {
    deviceTypeId: row.deviceTypeId,
    deviceMac: row.deviceMac,
    deviceStatus: row.deviceStatus,
    deviceProjectId: row.deviceProjectId,
    projectRemark: row.projectRemark ?? '',
    deviceSn: row.deviceSn
  })
  dialogVisible.value = true
  void Promise.resolve().then(() => formRef.value?.clearValidate())
}

async function saveDevice() {
  if (!formRef.value) {
    return
  }
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  try {
    const payload: DeviceSaveDTO = {
      deviceTypeId: form.deviceTypeId,
      deviceMac: form.deviceMac,
      deviceStatus: form.deviceStatus,
      deviceProjectId: form.deviceProjectId,
      projectRemark: form.projectRemark
    }
    if (editing.value) {
      await updateDevice(editingId.value, payload)
    } else {
      await createDevice(payload)
    }
    dialogVisible.value = false
    ElMessage.success('保存成功')
    await load()
  } catch {
    // 错误信息由请求拦截器统一提示
  }
}

async function removeDevice(row: DeviceVO) {
  try {
    await ElMessageBox.confirm(`是否删除设备「${row.deviceSn}」？`, '提示', { type: 'warning' })
    await deleteDevice(row.id)
    ElMessage.success('删除成功')
    await load()
  } catch {
    // 用户取消或请求失败
  }
}

const statusDialogVisible = ref(false)
const statusDevice = ref<DeviceVO>()
const nextStatus = ref(1)

function openStatus(row: DeviceVO) {
  statusDevice.value = row
  nextStatus.value = row.deviceStatus
  statusDialogVisible.value = true
}

async function saveStatus() {
  if (!statusDevice.value) {
    return
  }
  try {
    await changeDeviceStatus(statusDevice.value.id, nextStatus.value)
    statusDialogVisible.value = false
    ElMessage.success('设备状态已修改')
    await load()
  } catch {
    // 错误信息由请求拦截器统一提示
  }
}

const bindVisible = ref(false)
const bindDeviceRow = ref<DeviceVO>()
const bindProjectId = ref('')
const unboundDevices = ref<DeviceOptionVO[]>([])
const bindDeviceId = ref('')

async function openBind(row?: DeviceVO) {
  bindDeviceRow.value = row
  bindDeviceId.value = row?.id ?? ''
  bindProjectId.value = query.projectId || projectOptions.value[0]?.id || ''
  if (!row) {
    unboundDevices.value = (await fetchUnboundDevices()).data
  }
  bindVisible.value = true
}

async function saveBind() {
  if (!bindProjectId.value) {
    ElMessage.warning('请选择部署项目')
    return
  }
  try {
    const id = bindDeviceId.value || unboundDevices.value.find((item) => item.id === bindDeviceId.value)?.id
    if (!id) {
      ElMessage.warning('请选择设备')
      return
    }
    await bindDevice(id, bindProjectId.value)
    bindVisible.value = false
    ElMessage.success('设备已绑定项目')
    await load()
  } catch {
    // 错误信息由请求拦截器统一提示
  }
}

async function unbind(row: DeviceVO) {
  try {
    await ElMessageBox.confirm(`是否将设备「${row.deviceSn}」解绑项目？`, '提示', { type: 'warning' })
    await unbindDevice(row.id)
    ElMessage.success('设备已解绑')
    await load()
  } catch {
    // 用户取消或请求失败
  }
}

function statusTagType(status: number) {
  if (status === 1) return 'success'
  if (status === 2) return 'warning'
  return 'info'
}

onMounted(async () => {
  if (routeProjectId.value) {
    query.projectId = routeProjectId.value
    localStorage.setItem('autoiot_project_id', routeProjectId.value)
  }
  await load()
})
</script>

<template>
  <div>
    <PageHeader
      :eyebrow="routeProjectId ? 'PROJECT DEVICES' : 'DEVICE FLEET'"
      :title="routeProjectId ? '项目设备' : '设备管理'"
      :description="routeProjectId ? '查看当前项目中的设备分布、运行状态与部署备注。' : '集中管理设备资产、接入类型与项目归属，保持设备状态实时清晰。'"
    >
      <el-button v-if="routeProjectId" class="soft-button" @click="router.push('/project')">
        <el-icon><Back /></el-icon>返回项目列表
      </el-button>
    </PageHeader>

    <section class="summary-strip">
      <div><span>匹配设备</span><strong>{{ total }}</strong></div>
      <div><span>当前展示</span><strong>{{ rows.length }}</strong></div>
      <div><span>可选类型</span><strong>{{ typeOptions.length }}</strong></div>
      <div class="summary-note">
        <el-icon><CircleCheck /></el-icon>
        {{ canManageProject ? '可维护设备状态、备注与项目绑定' : '当前为只读视图' }}
      </div>
    </section>

    <div class="surface-panel query-panel">
      <el-form inline>
        <el-form-item v-if="!routeProjectId" label="项目">
          <el-select
            :model-value="query.projectId"
            placeholder="全部项目"
            clearable
            style="width: 180px"
            @change="onProjectChange"
          >
            <el-option
              v-for="item in projectOptions"
              :key="item.id"
              :label="item.projectName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="设备类型">
          <el-select v-model="query.deviceTypeId" placeholder="全部" clearable style="width: 150px">
            <el-option
              v-for="item in typeOptions"
              :key="item.id"
              :label="item.deviceTypeName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.deviceStatus" placeholder="全部" clearable style="width: 120px">
            <el-option
              v-for="item in statusOptions"
              :key="item.dictCode"
              :label="item.dictName"
              :value="item.dictCode"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="SN">
          <el-input v-model="query.deviceSn" placeholder="请输入SN" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" class="pill-primary" @click="load">
            <el-icon><Search /></el-icon>查询
          </el-button>
          <el-button class="soft-button" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="surface-panel table-panel">
      <div class="toolbar">
        <el-button v-if="userStore.isAdmin" type="primary" class="pill-primary" @click="openCreate">
          <el-icon><Plus /></el-icon>新增设备
        </el-button>
        <el-button v-if="canManageProject" class="soft-button" @click="openBind()">
          <el-icon><Link /></el-icon>绑定设备
        </el-button>
        <span class="toolbar-spacer"></span>
        <span class="panel-meta">已加载 {{ rows.length }} / {{ total }}</span>
      </div>

      <el-table :data="rows" v-loading="loading" class="data-table" size="large" style="width: 100%">
        <el-table-column prop="deviceSn" label="设备SN" min-width="180" />
        <el-table-column prop="deviceTypeName" label="设备类型" min-width="130" />
        <el-table-column prop="deviceMac" label="MAC地址" min-width="160" />
        <el-table-column label="版本号" width="120"><template #default="{ row }">{{ row.agentVersion || '未知' }}</template></el-table-column>
        <el-table-column label="在线状态" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.onlineStatus === 1" type="success" size="small">在线</el-tag>
            <el-tag v-else-if="row.onlineStatus === 0" type="info" size="small">离线</el-tag>
            <span v-else>未知</span>
          </template>
        </el-table-column>
        <el-table-column label="设备状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.deviceStatus)" size="small">
              {{ row.deviceStatusName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="deviceProjectName" label="归属项目" min-width="130" />
        <el-table-column prop="projectRemark" label="项目备注" min-width="180" show-overflow-tooltip />
        <el-table-column prop="createdTime" label="创建时间" min-width="170" />
        <el-table-column label="操作" width="340" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push({ name: 'DeviceDetail', params: { id: row.id } })">详情</el-button>
            <el-button v-if="canManageProject" link type="primary" size="small" @click="openEdit(row)">
              {{ userStore.isAdmin ? '编辑' : '备注' }}
            </el-button>
            <el-button v-if="canManageProject" link type="primary" size="small" @click="openStatus(row)">状态</el-button>
            <el-button v-if="canManageProject && row.deviceProjectId" link type="primary" size="small" @click="unbind(row)">解绑</el-button>
            <el-button v-else-if="canManageProject" link type="primary" size="small" @click="openBind(row)">绑定</el-button>
            <el-button v-if="userStore.isAdmin" link type="danger" size="small" @click="removeDevice(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="onSizeChange"
          @current-change="onPageChange"
        />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" class="sleek-dialog" :title="editing ? (userStore.isAdmin ? '编辑设备' : '设备项目备注') : '新增设备'" width="560px">
      <el-alert
        v-if="editing && !userStore.isAdmin"
        type="info"
        :closable="false"
        show-icon
        title="项目负责人仅可修改设备项目备注"
        style="margin-bottom: 12px"
      />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="设备SN">
          <el-input :model-value="form.deviceSn || '保存后自动生成'" disabled />
          <div class="form-tip">SN由系统自动生成，创建后不可修改</div>
        </el-form-item>
        <el-form-item label="设备类型" prop="deviceTypeId">
          <el-select
            v-model="form.deviceTypeId"
            placeholder="选择设备类型"
            style="width: 100%"
            :disabled="!userStore.isAdmin"
          >
            <el-option
              v-for="item in typeOptions"
              :key="item.id"
              :label="item.deviceTypeName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="MAC地址" prop="deviceMac">
          <el-input v-model="form.deviceMac" placeholder="00:1A:2B:3C:4D:5E" :disabled="editing" />
          <div class="form-tip">MAC地址创建后不可修改</div>
        </el-form-item>
        <el-form-item label="设备状态" prop="deviceStatus">
          <el-select v-model="form.deviceStatus" style="width: 100%" :disabled="!userStore.isAdmin">
            <el-option
              v-for="item in statusOptions"
              :key="item.dictCode"
              :label="item.dictName"
              :value="item.dictCode"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="部署项目">
          <el-select
            v-model="form.deviceProjectId"
            placeholder="不部署"
            clearable
            style="width: 100%"
            :disabled="!userStore.isAdmin"
          >
            <el-option
              v-for="item in projectOptions"
              :key="item.id"
              :label="item.projectName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="项目备注" prop="projectRemark">
          <el-input
            v-model="form.projectRemark"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="请输入设备项目备注，最多200字"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveDevice">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="statusDialogVisible" class="sleek-dialog" title="修改设备状态" width="420px">
      <el-select v-model="nextStatus" style="width: 100%">
        <el-option
          v-for="item in statusOptions"
          :key="item.dictCode"
          :label="item.dictName"
          :value="item.dictCode"
        />
      </el-select>
      <template #footer>
        <el-button @click="statusDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveStatus">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="bindVisible" class="sleek-dialog" title="绑定设备到项目" width="500px">
      <el-form label-width="90px">
        <el-form-item label="设备">
          <el-select v-if="bindDeviceRow" v-model="bindDeviceId" disabled style="width: 100%">
            <el-option :label="bindDeviceRow.deviceSn" :value="bindDeviceRow.id" />
          </el-select>
          <el-select v-else v-model="bindDeviceId" filterable placeholder="选择未分配设备" style="width: 100%">
            <el-option
              v-for="item in unboundDevices"
              :key="item.id"
              :label="`${item.deviceSn} - ${item.deviceMac}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="项目">
          <el-select v-model="bindProjectId" placeholder="选择项目" style="width: 100%">
            <el-option
              v-for="item in projectOptions"
              :key="item.id"
              :label="item.projectName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bindVisible = false">取消</el-button>
        <el-button type="primary" @click="saveBind">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
