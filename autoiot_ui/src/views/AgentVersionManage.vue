<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { fetchDeviceTypes, type DeviceTypeVO } from '@/api/device'
import { fetchAgentVersions, createAgentVersion, updateAgentVersion, deleteAgentVersion, type AgentVersionVO } from '@/api/agentVersion'

const rows = ref<AgentVersionVO[]>([])
const types = ref<DeviceTypeVO[]>([])
const total = ref(0)
const loading = ref(false)
const failed = ref(false)
const visible = ref(false)
const saving = ref(false)
const editId = ref('')
const query = reactive({ version: '', pageNum: 1, pageSize: 10 })
const form = reactive({ version: '', deviceTypeIds: [] as string[], url: '', remark: '' })
const formRef = ref<FormInstance>()
const rules: FormRules = {
  version: [{ required: true, pattern: /^(0|[1-9][0-9]*)[.](0|[1-9][0-9]*)[.](0|[1-9][0-9]*)$/, message: '请输入如1.0.0的版本号', trigger: 'blur' }],
  deviceTypeIds: [{ required: true, type: 'array', min: 1, message: '请选择设备类型', trigger: 'change' }],
  url: [{ required: true, pattern: /^https?:\/\//, message: '请输入HTTP或HTTPS安装包地址', trigger: 'blur' }]
}
async function load() {
  loading.value = true
  failed.value = false
  try { const res = await fetchAgentVersions(query); rows.value = res.data.records; total.value = res.data.total }
  catch { failed.value = true; rows.value = [] }
  finally { loading.value = false }
}
async function open(row?: AgentVersionVO) {
  try {
    types.value = (await fetchDeviceTypes()).data
    editId.value = row?.id ?? ''
    Object.assign(form, { version: row?.version ?? '', deviceTypeIds: [...(row?.deviceTypeIds ?? [])],
      url: row?.url ?? '', remark: row?.remark ?? '' })
    visible.value = true
  } catch { /* request interceptor handles errors */ }
}
async function save() {
  if (!await formRef.value?.validate().catch(() => false)) return
  saving.value = true
  try {
    if (editId.value) await updateAgentVersion(editId.value, form)
    else await createAgentVersion(form)
    visible.value = false
    ElMessage.success('保存成功')
    await load()
  } catch { /* request interceptor handles errors */ }
  finally { saving.value = false }
}
async function remove(row: AgentVersionVO) {
  try { await ElMessageBox.confirm('确定删除版本 ' + row.version + '？', '提示', { type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' }) }
  catch { return }
  try {
    await deleteAgentVersion(row.id)
    if (rows.value.length === 1 && query.pageNum > 1) query.pageNum--
    await load()
  } catch { /* request interceptor handles errors */ }
}
onMounted(load)
</script>

<template>
  <div>
    <h2 class="page-title">设备版本</h2>
    <div class="card">
      <div class="toolbar">
        <el-input v-model="query.version" placeholder="版本号" maxlength="32" clearable style="width: 200px" @keyup.enter="query.pageNum = 1; load()" />
        <el-button @click="query.pageNum = 1; load()">查询</el-button>
        <el-button type="primary" @click="open()">新增版本</el-button>
      </div>
      <el-alert v-if="failed" title="版本列表加载失败，请重试" type="error" :closable="false" />
      <el-table v-loading="loading" :data="rows" empty-text="暂无数据">
        <el-table-column prop="version" label="版本号" width="120" />
        <el-table-column label="设备类型" min-width="180"><template #default="{ row }">{{ row.deviceTypeNames.join('、') }}</template></el-table-column>
        <el-table-column prop="url" label="安装包地址" min-width="240" show-overflow-tooltip />
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column prop="createdTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="150" fixed="right"><template #default="{ row }">
          <el-button link type="primary" @click="open(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template></el-table-column>
      </el-table>
      <div class="pagination"><el-pagination v-model:current-page="query.pageNum" :page-size="query.pageSize" :total="total" layout="total, prev, pager, next" @current-change="load" /></div>
    </div>
    <el-dialog v-model="visible" :title="editId ? '编辑版本' : '新增版本'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="版本号" prop="version"><el-input v-model="form.version" maxlength="32" /></el-form-item>
        <el-form-item label="设备类型" prop="deviceTypeIds"><el-select v-model="form.deviceTypeIds" multiple style="width:100%">
          <el-option v-for="type in types" :key="type.id" :label="type.deviceTypeName" :value="type.id" />
        </el-select></el-form-item>
        <el-form-item label="安装包地址" prop="url"><el-input v-model="form.url" maxlength="2048" /></el-form-item>
        <el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" maxlength="500" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="visible = false">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存</el-button></template>
    </el-dialog>
  </div>
</template>
