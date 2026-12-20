<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { fetchDictItems, type DictItemVO } from '@/api/dict'
import {
  createProject,
  deleteProject,
  fetchProjects,
  updateProject,
  type ProjectQuery,
  type ProjectSaveDTO,
  type ProjectVO
} from '@/api/project'
import { fetchUserOptions, type UserOptionVO } from '@/api/user'
import PageHeader from '@/components/PageHeader.vue'

const router = useRouter()
const userStore = useUserStore()

const query = reactive<ProjectQuery>({
  projectName: '',
  projectStatus: undefined,
  pageNum: 1,
  pageSize: 10
})
const rows = ref<ProjectVO[]>([])
const total = ref(0)
const loading = ref(false)
const statusOptions = ref<DictItemVO[]>([])
const userOptions = ref<UserOptionVO[]>([])
const manageCount = computed(() => rows.value.filter((row) => canManage(row)).length)

const dialogVisible = ref(false)
const editing = ref(false)
const editingId = ref('')
const form = reactive<ProjectSaveDTO>({
  projectName: '',
  projectDescription: '',
  projectAddr: '',
  projectStartTime: '',
  projectStatus: 0,
  projectUserId: ''
})
const formRef = ref<FormInstance>()

const rules: FormRules = {
  projectName: [{ required: true, message: '请输入项目名称', trigger: 'blur' }],
  projectStartTime: [{ required: true, message: '请选择项目启动时间', trigger: 'change' }],
  projectStatus: [{ required: true, message: '请选择项目状态', trigger: 'change' }],
  projectUserId: [{ required: true, message: '请选择项目负责人', trigger: 'change' }]
}

async function load() {
  loading.value = true
  try {
    const [list, dicts] = await Promise.all([
      fetchProjects(query),
      fetchDictItems('project_status')
    ])
    rows.value = list.data.records
    total.value = list.data.total
    statusOptions.value = dicts.data
    // 负责人下拉是管理员专属接口，项目负责人不得调用，否则会被拦为"仅管理员可操作用户管理"
    if (userStore.isAdmin) {
      const users = await fetchUserOptions()
      userOptions.value = users.data
    } else {
      userOptions.value = []
    }
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.projectName = ''
  query.projectStatus = undefined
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
    projectName: '',
    projectDescription: '',
    projectAddr: '',
    projectStartTime: '',
    projectStatus: 0,
    projectUserId: ''
  })
  dialogVisible.value = true
  void Promise.resolve().then(() => formRef.value?.clearValidate())
}

function openEdit(row: ProjectVO) {
  editing.value = true
  editingId.value = row.id
  Object.assign(form, {
    projectName: row.projectName,
    projectDescription: row.projectDescription ?? '',
    projectAddr: row.projectAddr ?? '',
    projectStartTime: row.projectStartTime,
    projectStatus: row.projectStatus,
    projectUserId: row.projectUserId
  })
  dialogVisible.value = true
  void Promise.resolve().then(() => formRef.value?.clearValidate())
}

async function saveProject() {
  if (!formRef.value) {
    return
  }
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  try {
    if (editing.value) {
      await updateProject(editingId.value, form)
    } else {
      await createProject(form)
    }
    dialogVisible.value = false
    ElMessage.success('保存成功')
    await load()
  } catch {
    // 错误信息由请求拦截器统一提示
  }
}

async function removeProject(row: ProjectVO) {
  try {
    await ElMessageBox.confirm(`是否删除项目「${row.projectName}」？`, '提示', { type: 'warning' })
    await deleteProject(row.id)
    ElMessage.success('删除成功')
    await load()
  } catch {
    // 用户取消或请求失败
  }
}

function statusTagType(status: number) {
  if (status === 1) return 'success'
  if (status === 2) return 'warning'
  if (status === 3) return 'danger'
  if (status === 4) return 'info'
  return 'primary'
}

function openDevices(row: ProjectVO) {
  localStorage.setItem('autoiot_project_id', row.id)
  void router.push(`/project-device/${row.id}`)
}

function canManage(row: ProjectVO) {
  return userStore.isAdmin || row.projectRole === 1
}

onMounted(load)
</script>

<template>
  <div>
    <PageHeader
      eyebrow="PROJECT SPACE"
      title="项目管理"
      description="以项目为边界组织设备、成员与运行状态，让每个场景清晰可见。"
    >
      <el-button v-if="userStore.isAdmin" type="primary" class="pill-primary" @click="openCreate">
        <el-icon><Plus /></el-icon>
        新增项目
      </el-button>
    </PageHeader>

    <section class="summary-strip">
      <div><span>项目总数</span><strong>{{ total }}</strong></div>
      <div><span>当前展示</span><strong>{{ rows.length }}</strong></div>
      <div><span>可管理</span><strong>{{ manageCount }}</strong></div>
      <div class="summary-note">
        <el-icon><CircleCheck /></el-icon>
        {{ userStore.isAdmin ? '你拥有全局项目管理权限' : '仅负责项目支持编辑，其余项目只读' }}
      </div>
    </section>

    <div class="surface-panel query-panel">
      <el-form inline>
        <el-form-item label="项目名称">
          <el-input v-model="query.projectName" placeholder="请输入项目名称" clearable />
        </el-form-item>
        <el-form-item label="项目状态">
          <el-select v-model="query.projectStatus" placeholder="全部" clearable style="width: 140px">
            <el-option
              v-for="item in statusOptions"
              :key="item.dictCode"
              :label="item.dictName"
              :value="item.dictCode"
            />
          </el-select>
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
      <div class="panel-heading">
        <div>
          <span class="panel-kicker">PROJECT LIST</span>
          <h3>项目列表</h3>
        </div>
        <span class="panel-meta">共 {{ total }} 个项目</span>
      </div>

      <el-table :data="rows" v-loading="loading" class="data-table" size="large" style="width: 100%">
        <el-table-column label="项目名称" min-width="140">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              size="small"
              @click="openDevices(row)"
            >
              {{ row.projectName }}
            </el-button>
          </template>
        </el-table-column>
        <el-table-column prop="projectUserName" label="项目负责人" min-width="110" />
        <el-table-column prop="projectAddr" label="项目地址" min-width="160" />
        <el-table-column prop="projectStartTime" label="启动时间" min-width="170" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.projectStatus)" size="small">
              {{ row.projectStatusName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="projectDescription" label="项目描述" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDevices(row)">项目设备</el-button>
            <el-button v-if="canManage(row)" link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="userStore.isAdmin" link type="danger" size="small" @click="removeProject(row)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" class="sleek-dialog" :title="editing ? '编辑项目' : '新增项目'" width="580px">
      <el-alert
        v-if="!userStore.isAdmin"
        type="info"
        :closable="false"
        show-icon
        title="项目负责人仅可修改项目描述和项目状态"
        style="margin-bottom: 12px"
      />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="项目名称" prop="projectName">
          <el-input v-model="form.projectName" placeholder="请输入项目名称" :disabled="editing" />
        </el-form-item>
        <el-form-item label="项目描述">
          <el-input v-model="form.projectDescription" type="textarea" :rows="2" placeholder="请输入项目描述" />
        </el-form-item>
        <el-form-item label="项目地址">
          <el-input v-model="form.projectAddr" placeholder="请输入项目地址" :disabled="!userStore.isAdmin" />
        </el-form-item>
        <el-form-item label="启动时间" prop="projectStartTime">
          <el-date-picker
            v-model="form.projectStartTime"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择启动时间"
            style="width: 100%"
            :disabled="!userStore.isAdmin"
          />
        </el-form-item>
        <el-form-item label="项目状态" prop="projectStatus">
          <el-select v-model="form.projectStatus" style="width: 100%">
            <el-option
              v-for="item in statusOptions"
              :key="item.dictCode"
              :label="item.dictName"
              :value="item.dictCode"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="项目负责人" prop="projectUserId">
          <el-select
            v-model="form.projectUserId"
            filterable
            placeholder="选择负责人"
            style="width: 100%"
            :disabled="!userStore.isAdmin"
          >
            <el-option
              v-for="item in userOptions"
              :key="item.id"
              :label="item.label"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveProject">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>
