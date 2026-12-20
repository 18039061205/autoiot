<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import {
  changeUserStatus,
  checkUserName,
  createUser,
  deleteUser,
  fetchGrants,
  fetchUsers,
  updateUser,
  type UserQuery,
  type UserSaveDTO,
  type UserVO
} from '@/api/user'
import { fetchProjectOptions, type ProjectOptionVO } from '@/api/project'
import PageHeader from '@/components/PageHeader.vue'

const PHONE_PATTERN = /^(1[3-9]\d{9}|0\d{2,3}-?\d{7,8})$/
const PASSWORD_PATTERN = /^(?=.*[A-Za-z])(?=.*\d)(?=.*[^A-Za-z0-9]).{7,}$/
const currentYear = new Date().getFullYear()
const years = Array.from({ length: currentYear - 1949 + 1 }, (_, index) => currentYear - index)
const months = Array.from({ length: 12 }, (_, index) => String(index + 1).padStart(2, '0'))

const query = reactive<UserQuery>({
  userName: '',
  nickName: '',
  phone: '',
  pageNum: 1,
  pageSize: 10
})
const rows = ref<UserVO[]>([])
const total = ref(0)
const loading = ref(false)
const projectOptions = ref<ProjectOptionVO[]>([])
const adminCount = computed(() => rows.value.filter((row) => row.isAdmin === 1).length)
const enabledCount = computed(() => rows.value.filter((row) => row.status === 1).length)

const dialogVisible = ref(false)
const editing = ref(false)
const form = reactive<UserSaveDTO>({})
const formRef = ref<FormInstance>()
const formKey = ref(0)
const birthYear = ref<number>()
const birthMonth = ref<string>()
const birthDay = ref<string>()
const days = computed(() => {
  if (!birthYear.value || !birthMonth.value) {
    return []
  }
  const count = new Date(birthYear.value, Number(birthMonth.value), 0).getDate()
  return Array.from({ length: count }, (_, index) => String(index + 1).padStart(2, '0'))
})

watch(days, (list) => {
  if (birthDay.value && !list.includes(birthDay.value)) {
    birthDay.value = undefined
  }
})

watch([birthYear, birthMonth, birthDay], () => {
  form.birthday = birthYear.value && birthMonth.value && birthDay.value
    ? `${birthYear.value}-${birthMonth.value}-${birthDay.value}`
    : undefined
})

async function validateUserName(_rule: any, value: any, callback: (error?: string | Error) => void) {
  const name = typeof value === 'string' ? value.trim() : ''
  if (!name) {
    callback()
    return
  }
  try {
    const res = await checkUserName(name, editing.value ? form.id : undefined)
    callback(res.data ? undefined : new Error('登录名已存在'))
  } catch {
    callback()
  }
}

function validatePasswordOnEdit(_rule: any, value: any, callback: (error?: string | Error) => void) {
  if (value && !PASSWORD_PATTERN.test(String(value))) {
    callback(new Error('密码需包含字母、数字和符号，且长度大于6位'))
    return
  }
  callback()
}

function validateConfirmPassword(_rule: any, value: any, callback: (error?: string | Error) => void) {
  if (editing.value && !form.password && !value) {
    callback()
    return
  }
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
    return
  }
  callback()
}

function onPasswordInput() {
  if (form.confirmPassword) {
    void formRef.value?.validateField('confirmPassword')
  }
}

const rules = computed<FormRules>(() => ({
  userName: [
    { required: true, message: '请输入登录名', trigger: 'blur' },
    { validator: validateUserName, trigger: 'blur' }
  ],
  password: editing.value
    ? [{ validator: validatePasswordOnEdit, trigger: 'blur' }]
    : [
        { required: true, message: '请输入密码', trigger: 'blur' },
        {
          pattern: PASSWORD_PATTERN,
          message: '密码需包含字母、数字和符号，且长度大于6位',
          trigger: 'blur'
        }
      ],
  confirmPassword: editing.value
    ? [{ validator: validateConfirmPassword, trigger: 'blur' }]
    : [
        { required: true, message: '请再次输入密码', trigger: 'blur' },
        { validator: validateConfirmPassword, trigger: 'blur' }
      ],
  phone: [{ pattern: PHONE_PATTERN, message: '电话格式不正确', trigger: 'blur' }]
}))

async function load() {
  loading.value = true
  try {
    const res = await fetchUsers(query)
    rows.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.userName = ''
  query.nickName = ''
  query.phone = ''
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
  formKey.value += 1
  Object.assign(form, {
    id: undefined,
    userName: '',
    password: '',
    confirmPassword: '',
    nickName: '',
    phone: '',
    birthday: undefined,
    isAdmin: 0,
    status: 1,
    projectIds: []
  })
  birthYear.value = undefined
  birthMonth.value = undefined
  birthDay.value = undefined
  dialogVisible.value = true
  void nextTick(() => formRef.value?.clearValidate())
}

async function openEdit(row: UserVO) {
  editing.value = true
  formKey.value += 1
  const grants = await fetchGrants(row.id)
  const parts = row.birthday?.split('-') ?? []
  birthYear.value = parts[0] ? Number(parts[0]) : undefined
  birthMonth.value = parts[1] || undefined
  birthDay.value = parts[2] || undefined
  Object.assign(form, {
    id: row.id,
    userName: row.userName,
    password: '',
    confirmPassword: '',
    nickName: row.nickName ?? '',
    phone: row.phone ?? '',
    birthday: row.birthday ?? '',
    isAdmin: row.isAdmin,
    status: row.status,
    projectIds: grants.data.map((item) => item.projectId)
  })
  dialogVisible.value = true
  void nextTick(() => formRef.value?.clearValidate())
}

async function saveUser() {
  if (!formRef.value) {
    return
  }
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  try {
    const payload = { ...form, userName: form.userName?.trim() }
    if (editing.value) {
      await updateUser(payload)
    } else {
      await createUser(payload)
    }
    dialogVisible.value = false
    ElMessage.success('保存成功')
    await load()
  } catch {
    // 错误信息由请求拦截器统一提示
  }
}

async function removeUser(row: UserVO) {
  try {
    await ElMessageBox.confirm(`是否删除用户「${row.userName}」？`, '提示', { type: 'warning' })
    await deleteUser(row.id)
    ElMessage.success('删除成功')
    await load()
  } catch {
    // 用户取消或请求失败
  }
}

async function toggleStatus(row: UserVO) {
  const next = row.status === 1 ? 0 : 1
  await changeUserStatus(row.id, next)
  ElMessage.success(next === 1 ? '账号已启用' : '账号已停用')
  await load()
}

async function loadProjects() {
  projectOptions.value = (await fetchProjectOptions()).data
}

onMounted(async () => {
  await load()
  await loadProjects()
})
</script>

<template>
  <div>
    <PageHeader
      eyebrow="PEOPLE & ACCESS"
      title="成员管理"
      description="统一管理成员身份、账号状态与项目访问范围，让协作边界保持清晰。"
    >
      <el-button type="primary" class="pill-primary" @click="openCreate">
        <el-icon><Plus /></el-icon>
        新增成员
      </el-button>
    </PageHeader>

    <section class="summary-strip">
      <div><span>成员总数</span><strong>{{ total }}</strong></div>
      <div><span>当前页管理员</span><strong>{{ adminCount }}</strong></div>
      <div><span>当前页启用</span><strong>{{ enabledCount }}</strong></div>
      <div class="summary-note">
        <el-icon><Lock /></el-icon>
        账号安全策略与项目权限均在服务端校验
      </div>
    </section>

    <div class="surface-panel query-panel">
      <el-form inline>
        <el-form-item label="登录名">
          <el-input v-model="query.userName" placeholder="请输入登录名" clearable />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="query.nickName" placeholder="请输入昵称" clearable />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="query.phone" placeholder="请输入电话" clearable />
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
          <span class="panel-kicker">MEMBER DIRECTORY</span>
          <h3>成员列表</h3>
        </div>
        <span class="panel-meta">共 {{ total }} 位成员</span>
      </div>

      <el-table :data="rows" v-loading="loading" class="data-table" size="large" style="width: 100%">
        <el-table-column prop="userName" label="登录名" min-width="120" />
        <el-table-column prop="nickName" label="昵称" min-width="110" />
        <el-table-column prop="phone" label="电话" min-width="120" />
        <el-table-column prop="birthday" label="生日" min-width="110" />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="row.isAdmin === 1 ? 'warning' : 'info'" size="small">
              {{ row.isAdmin === 1 ? '管理员' : '普通用户' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdTime" label="创建时间" min-width="170" />
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" size="small" @click="toggleStatus(row)">
              {{ row.status === 1 ? '停用' : '启用' }}
            </el-button>
            <el-button link type="danger" size="small" @click="removeUser(row)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" class="sleek-dialog" :title="editing ? '编辑成员' : '新增成员'" width="580px">
      <el-form
        :key="formKey"
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="90px"
        autocomplete="off"
      >
        <el-form-item label="登录名" prop="userName">
          <el-input
            v-model="form.userName"
            name="autoiot-user-login-name"
            autocomplete="off"
            placeholder="请输入登录名"
            clearable
          />
        </el-form-item>
        <el-form-item :label="editing ? '新密码' : '密码'" prop="password">
          <el-input
            v-model="form.password"
            name="autoiot-user-new-password"
            type="password"
            autocomplete="new-password"
            show-password
            :placeholder="editing ? '不填则不修改密码' : '请输入密码'"
            @input="onPasswordInput"
          />
          <div class="form-tip">需包含字母、数字和符号，长度大于6位</div>
        </el-form-item>
        <el-form-item :label="editing ? '确认新密码' : '确认密码'" prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            name="autoiot-user-confirm-password"
            type="password"
            autocomplete="new-password"
            show-password
            :placeholder="editing ? '请再次输入新密码' : '请再次输入密码'"
          />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="form.nickName" placeholder="请输入昵称" clearable />
        </el-form-item>
        <el-form-item label="电话" prop="phone">
          <el-input v-model="form.phone" placeholder="手机号或座机号" clearable />
        </el-form-item>
        <el-form-item label="生日">
          <div class="birthday-selects">
            <el-select v-model="birthYear" placeholder="年" style="width: 96px">
              <el-option v-for="year in years" :key="year" :label="`${year}年`" :value="year" />
            </el-select>
            <el-select v-model="birthMonth" placeholder="月" style="width: 82px">
              <el-option v-for="month in months" :key="month" :label="`${month}月`" :value="month" />
            </el-select>
            <el-select
              v-model="birthDay"
              placeholder="日"
              style="width: 82px"
              :disabled="!birthYear || !birthMonth"
            >
              <el-option v-for="day in days" :key="day" :label="`${day}日`" :value="day" />
            </el-select>
          </div>
        </el-form-item>
        <el-form-item label="管理员">
          <el-switch
            v-model="form.isAdmin"
            :active-value="1"
            :inactive-value="0"
            active-text="是"
            inactive-text="否"
          />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch
            v-model="form.status"
            :active-value="1"
            :inactive-value="0"
            active-text="是"
            inactive-text="否"
          />
        </el-form-item>
        <el-form-item label="分配项目">
          <el-select
            v-model="form.projectIds"
            multiple
            filterable
            collapse-tags
            placeholder="可多选项目"
            style="width: 100%"
          >
            <el-option
              v-for="item in projectOptions"
              :key="item.id"
              :label="item.projectName"
              :value="item.id"
            />
          </el-select>
          <div class="form-tip">负责人关系由项目侧维护，此处分配的角色默认为只读</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveUser">确定</el-button>
      </template>
    </el-dialog>

  </div>
</template>
