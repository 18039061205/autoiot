<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Delete } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  changeUserStatus,
  createUser,
  deleteUser,
  fetchGrants,
  fetchUsers,
  saveGrants,
  updateUser,
  type ProjectGrantDTO,
  type UserQuery,
  type UserSaveDTO,
  type UserVO
} from '@/api/user'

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

const dialogVisible = ref(false)
const editing = ref(false)
const form = reactive<UserSaveDTO>({})

function openCreate() {
  editing.value = false
  Object.assign(form, {
    userName: '',
    password: '',
    nickName: '',
    phone: '',
    birthday: '',
    isAdmin: 0,
    status: 1
  })
  dialogVisible.value = true
}

function openEdit(row: UserVO) {
  editing.value = true
  Object.assign(form, {
    id: row.id,
    userName: row.userName,
    password: '',
    nickName: row.nickName ?? '',
    phone: row.phone ?? '',
    birthday: row.birthday ?? '',
    isAdmin: row.isAdmin,
    status: row.status
  })
  dialogVisible.value = true
}

async function saveUser() {
  if (!form.userName?.trim()) {
    ElMessage.warning('请输入登录名')
    return
  }
  if (!editing.value && !form.password?.trim()) {
    ElMessage.warning('请输入密码')
    return
  }
  try {
    if (editing.value) {
      await updateUser(form)
    } else {
      await createUser({ ...form, userName: form.userName.trim() })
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
    await ElMessageBox.confirm(`确认删除用户「${row.userName}」？`, '提示', { type: 'warning' })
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

const grantVisible = ref(false)
const grantUserId = ref('')
const grantUserName = ref('')
const grants = ref<ProjectGrantDTO[]>([])

async function openGrants(row: UserVO) {
  grantUserId.value = row.id
  grantUserName.value = row.userName
  const res = await fetchGrants(row.id)
  grants.value = res.data.length
    ? res.data.map((item) => ({ projectId: String(item.projectId), projectRole: item.projectRole }))
    : []
  grantVisible.value = true
}

function addGrant() {
  grants.value.push({ projectId: '', projectRole: 2 })
}

function removeGrant(index: number) {
  grants.value.splice(index, 1)
}

async function saveProjectGrants() {
  const payload = grants.value.filter((item) => item.projectId && String(item.projectId).trim())
  await saveGrants(grantUserId.value, payload)
  grantVisible.value = false
  ElMessage.success('项目权限已保存')
}

onMounted(load)
</script>

<template>
  <div>
    <h2 class="page-title">用户管理</h2>

    <div class="card" style="padding: 16px; margin-bottom: 16px">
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
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card" style="padding: 16px">
      <div class="toolbar">
        <el-button type="primary" @click="openCreate">新增用户</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" size="small" style="width: 100%">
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
            <el-button link type="primary" size="small" @click="openGrants(row)">项目权限</el-button>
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

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑用户' : '新增用户'" width="480px">
      <el-form label-width="80px">
        <el-form-item label="登录名">
          <el-input v-model="form.userName" placeholder="请输入登录名" />
        </el-form-item>
        <el-form-item :label="editing ? '新密码' : '密码'">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            :placeholder="editing ? '不填则不修改密码' : '请输入密码'"
          />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="form.nickName" placeholder="请输入昵称" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="form.phone" placeholder="请输入电话" />
        </el-form-item>
        <el-form-item label="生日">
          <el-date-picker
            v-model="form.birthday"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="用户类型">
          <el-select v-model="form.isAdmin" style="width: 100%">
            <el-option label="普通用户" :value="0" />
            <el-option label="管理员" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveUser">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="grantVisible" :title="`分配项目权限 - ${grantUserName}`" width="520px">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="项目表尚未建立，目前按项目ID授权；项目管理上线后可改为下拉选择。"
        style="margin-bottom: 12px"
      />
      <div v-for="(item, index) in grants" :key="index" class="grant-row">
        <el-input v-model="item.projectId" placeholder="项目ID" style="flex: 1" />
        <el-select v-model="item.projectRole" style="width: 130px">
          <el-option label="负责人" :value="0" />
          <el-option label="编辑" :value="1" />
          <el-option label="只读" :value="2" />
        </el-select>
        <el-button :icon="Delete" @click="removeGrant(index)" />
      </div>
      <el-button style="margin-top: 8px" @click="addGrant">添加项目</el-button>
      <template #footer>
        <el-button @click="grantVisible = false">取消</el-button>
        <el-button type="primary" @click="saveProjectGrants">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
