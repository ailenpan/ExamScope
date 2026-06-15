<template>
  <section :class="['resource-section', { 'resource-section--embedded': embedded }]">
    <div v-if="showHeader" class="view-title">
      <div>
        <p>{{ titleText }}</p>
        <h2>{{ subtitleText }}</h2>
      </div>
      <div class="toolbar-actions">
        <el-input v-model="keyword" class="search" clearable placeholder="搜索当前数据" @keyup.enter="load" />
        <el-button @click="load">查询</el-button>
        <el-button v-if="showImport" :loading="importing" @click="openImport">导入 Excel</el-button>
        <el-button v-if="showCreate" type="primary" @click="openCreate">新增</el-button>
      </div>
    </div>
    <div v-else class="section-toolbar">
      <el-input v-model="keyword" class="search" clearable placeholder="搜索当前分类" @keyup.enter="load" />
      <el-button @click="load">查询</el-button>
      <el-button v-if="showImport" :loading="importing" @click="openImport">导入 Excel</el-button>
      <el-button v-if="showCreate" type="primary" @click="openCreate">新增</el-button>
    </div>

    <input ref="importInput" type="file" accept=".xlsx,.xls" hidden @change="handleImportFile" />

    <el-table v-loading="loading" class="data-table" :data="rows" row-key="id">
      <el-table-column v-for="column in columns" :key="column.prop" :prop="column.prop" :label="column.label" :width="column.width">
        <template #default="{ row, $index }">
          <el-switch
            v-if="column.type === 'switch'"
            :model-value="row[column.prop] === 1"
            @change="(value) => toggle(row, column, value)"
          />
          <span v-else class="cell-text">{{ formatCell(row, column, $index) }}</span>
        </template>
      </el-table-column>
      <el-table-column fixed="right" label="操作" width="180">
        <template #default="{ row }">
          <el-button v-if="primaryAction === 'select'" link type="primary" @click="emit('select', row)">{{ primaryActionLabel }}</el-button>
          <el-button v-else link type="primary" @click="openEdit(row)">{{ primaryActionLabel }}</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <span>共 {{ total }} 条</span>
      <el-pagination layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="page" @current-change="load" />
    </div>

    <el-drawer v-model="drawerOpen" :title="editingId ? '编辑数据' : '新增数据'" size="520px" class="edit-drawer">
      <el-form label-position="top" :model="form">
        <template v-for="field in editableFields" :key="field.prop">
          <el-form-item :label="field.label" :required="field.required">
            <el-switch v-if="field.type === 'switch'" v-model="form[field.prop]" :active-value="1" :inactive-value="0" />
            <OptionDialogField v-else-if="field.type === 'select'" v-model="form[field.prop]" :field="field" />
            <el-input-number v-else-if="field.type === 'number'" v-model="form[field.prop]" :min="0" controls-position="right" />
            <el-date-picker
              v-else-if="field.type === 'datetime'"
              v-model="form[field.prop]"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss"
              placeholder="选择发布时间"
            />
            <el-date-picker
              v-else-if="field.type === 'date'"
              v-model="form[field.prop]"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择发布日期"
            />
            <el-input v-else-if="field.type === 'textarea'" v-model="form[field.prop]" type="textarea" :rows="4" />
            <el-input v-else-if="field.type === 'password'" v-model="form[field.prop]" type="password" show-password :placeholder="field.placeholder" />
            <div v-else-if="field.type === 'image'" class="image-editor">
              <el-input v-model="form[field.prop]" :placeholder="field.label" />
              <div class="image-actions">
                <label class="image-file-button">
                  选择图片
                  <input type="file" accept="image/*" @change="(event) => selectImage(event, field.prop)" />
                </label>
                <a v-if="form[field.prop]" class="preview-link" :href="resolveAssetUrl(form[field.prop])" target="_blank">查看图片</a>
              </div>
              <img v-if="form[field.prop]" class="image-preview" :src="resolveAssetUrl(form[field.prop])" :alt="field.label" />
            </div>
            <el-input v-else v-model="form[field.prop]" :placeholder="field.placeholder || field.label" />
            <a v-if="field.type === 'url' && form[field.prop]" class="preview-link" :href="form[field.prop]" target="_blank">预览链接</a>
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="drawerOpen = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-drawer>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { API_BASE, batchResource, createResource, deleteResource, getResource, listResource, setResourceEnabled, updateResource, uploadAdminFile } from '../api'
import { getResourceConfig } from '../resourceConfig'
import OptionDialogField from './OptionDialogField.vue'

const props = defineProps({
  resource: { type: String, required: true },
  fixedParams: { type: Object, default: () => ({}) },
  hiddenFields: { type: Array, default: () => [] },
  showHeader: { type: Boolean, default: true },
  showCreate: { type: Boolean, default: true },
  embedded: { type: Boolean, default: false },
  title: { type: String, default: '' },
  subtitle: { type: String, default: '' },
  primaryAction: { type: String, default: 'edit' },
  primaryActionLabel: { type: String, default: '编辑' }
})

const emit = defineEmits(['select'])

const loading = ref(false)
const saving = ref(false)
const importing = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const drawerOpen = ref(false)
const editingId = ref(null)
const importInput = ref(null)
const form = reactive({})

const config = computed(() => getResourceConfig(props.resource))
const hiddenSet = computed(() => new Set(props.hiddenFields))
const titleText = computed(() => props.title || config.value.title)
const subtitleText = computed(() => props.subtitle || config.value.subtitle)
const columns = computed(() => config.value.columns
  .map((name) => config.value.fields.find((field) => field.prop === name) || { prop: name, label: name })
  .filter((field) => !hiddenSet.value.has(field.prop)))
const editableFields = computed(() => config.value.fields.filter((field) => !field.readonly && !hiddenSet.value.has(field.prop)))
const allowedPayloadFields = computed(() => new Set(config.value.fields.map((field) => field.prop)))
const showImport = computed(() => props.showCreate && ['retest-list', 'admission-list'].includes(props.resource))

watch(() => [props.resource, JSON.stringify(props.fixedParams)], () => {
  page.value = 1
  keyword.value = ''
  load()
})

async function load() {
  loading.value = true
  try {
    const data = await listResource(props.resource, {
      page: page.value,
      size: pageSize.value,
      keyword: keyword.value,
      ...props.fixedParams
    })
    rows.value = await hydrateRows(data.records || [])
    total.value = data.total
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  resetForm()
  if (props.resource === 'school-rankings') {
    form.sortOrder = total.value + 1
  }
  drawerOpen.value = true
}

function openEdit(row) {
  editingId.value = row.id
  resetForm(row)
  drawerOpen.value = true
}

function resetForm(row = {}) {
  Object.keys(form).forEach((key) => delete form[key])
  config.value.fields.forEach((field) => {
    if (field.readonly) return
    form[field.prop] = normalizeFieldValue(field, row[field.prop] ?? defaultValue(field))
  })
  Object.assign(form, props.fixedParams)
}

function defaultValue(field) {
  if (field.multiple) return []
  if (field.type === 'number') return 0
  if (field.type === 'switch') return 1
  return ''
}

function normalizeFieldValue(field, value) {
  if (!field.multiple) return value
  if (Array.isArray(value)) return value
  if (value === null || value === undefined || value === '') return []
  return String(value).split(/\s+/).filter(Boolean)
}

function serializeForm(source) {
  const payload = filterPayloadFields(source)
  config.value.fields.forEach((field) => {
    if (field.multiple && Array.isArray(payload[field.prop])) {
      payload[field.prop] = payload[field.prop].join(' ')
    }
    if ((field.type === 'datetime' || field.type === 'date') && payload[field.prop] === '') {
      payload[field.prop] = null
    }
  })
  return payload
}

function filterPayloadFields(source) {
  return Object.fromEntries(
    Object.entries(source).filter(([key]) => allowedPayloadFields.value.has(key))
  )
}

function openImport() {
  importInput.value?.click()
}

async function selectImage(event, prop) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.error('请选择图片文件')
    return
  }
  try {
    const data = await uploadAdminFile(file)
    form[prop] = data.url
    ElMessage.success('图片已上传')
  } catch (error) {
    ElMessage.error(error.message || '上传失败')
  }
}

function resolveAssetUrl(value) {
  if (!value) return ''
  const url = String(value)
  if (url.startsWith('http://') || url.startsWith('https://') || url.startsWith('data:') || url.startsWith('blob:')) return url
  if (url.startsWith('/')) return `${API_BASE}${url}`
  return url
}

async function handleImportFile(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return
  importing.value = true
  try {
    const XLSX = await import('xlsx')
    const buffer = await file.arrayBuffer()
    const workbook = XLSX.read(buffer, { type: 'array' })
    const sheetName = workbook.SheetNames[0]
    if (!sheetName) {
      ElMessage.warning('Excel 文件中没有可导入的工作表')
      return
    }
    const importRows = workbookToRows(workbook.Sheets[sheetName], XLSX)
    if (!importRows.length) {
      ElMessage.warning('Excel 中没有可导入的数据')
      return
    }
    const count = await batchResource(props.resource, importRows)
    ElMessage.success(`已导入 ${count || importRows.length} 条数据`)
    await load()
  } catch (error) {
    ElMessage.error(error.message || '导入失败')
  } finally {
    importing.value = false
  }
}

function workbookToRows(sheet, XLSX) {
  const table = XLSX.utils.sheet_to_json(sheet, { header: 1, defval: '' })
  if (!table.length) return []
  const headers = table[0].map((header) => normalizeHeader(header))
  const headerMap = buildHeaderMap()
  return table.slice(1)
    .map((cells) => mapExcelRow(headers, cells, headerMap))
    .filter(hasImportContent)
    .map((row) => serializeForm({ ...row, ...props.fixedParams }))
}

function buildHeaderMap() {
  const map = new Map()
  config.value.fields.forEach((field) => {
    map.set(normalizeHeader(field.prop), field)
    map.set(normalizeHeader(field.label), field)
  })
  aliasHeaders().forEach(([header, prop]) => {
    const field = config.value.fields.find((item) => item.prop === prop)
    if (field) map.set(normalizeHeader(header), field)
  })
  return map
}

function aliasHeaders() {
  return [
    ['考生姓名', 'candidateName'],
    ['姓名', 'candidateName'],
    ['准考证号', 'candidateNo'],
    ['考生编号', 'candidateNo'],
    ['初始总分', 'preliminaryScore'],
    ['初试总分', 'preliminaryScore'],
    ['总分', 'preliminaryScore'],
    ['学校', 'schoolName'],
    ['所属学院', 'deptName'],
    ['学院', 'deptName'],
    ['专业代码', 'majorCode'],
    ['专业名称', 'majorName'],
    ['学习形式', 'studyType']
  ]
}

function mapExcelRow(headers, cells, headerMap) {
  const row = {}
  headers.forEach((header, index) => {
    const field = headerMap.get(header)
    if (!field) return
    const value = normalizeImportValue(field, cells[index])
    if (!isEmptyValue(value)) {
      row[field.prop] = value
    }
  })
  return row
}

function normalizeImportValue(field, value) {
  if (isEmptyValue(value)) return ''
  if (field.type !== 'number') return String(value).trim()
  const normalized = typeof value === 'number'
    ? value
    : Number(String(value).replace(/,/g, '').trim())
  return Number.isFinite(normalized) ? normalized : ''
}

function hasImportContent(row) {
  return Object.entries(row).some(([key, value]) => (
    !Object.prototype.hasOwnProperty.call(props.fixedParams, key) && !isEmptyValue(value)
  ))
}

function normalizeHeader(value) {
  return String(value || '').replace(/\s+/g, '').trim().toLowerCase()
}

function isEmptyValue(value) {
  return value === null || value === undefined || String(value).trim() === ''
}

async function save() {
  saving.value = true
  try {
    const payload = serializeForm({ ...form, ...props.fixedParams })
    if (editingId.value) {
      await updateResource(props.resource, editingId.value, payload)
    } else {
      await createResource(props.resource, payload)
    }
    ElMessage.success('保存成功')
    drawerOpen.value = false
    await load()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    saving.value = false
  }
}

async function toggle(row, column, value) {
  try {
    const nextValue = value ? 1 : 0
    if (column.prop === 'enabled') {
      await setResourceEnabled(props.resource, row.id, nextValue)
    } else {
      await updateResource(props.resource, row.id, { [column.prop]: nextValue })
    }
    row[column.prop] = nextValue
    if (props.resource === 'schools') {
      Object.assign(row, await getResource('schools', row.id))
    }
    ElMessage.success(column.prop === 'enabled' ? (value ? '已启用' : '已停用') : '已更新')
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function hydrateRows(records) {
  if (props.resource === 'school-rankings') {
    return records.map((row, index) => ({
      ...row,
      sortOrder: (page.value - 1) * pageSize.value + index + 1
    }))
  }
  if (props.resource !== 'schools') return records
  return Promise.all(records.map(async (row) => {
    try {
      return { ...row, ...(await getResource('schools', row.id)) }
    } catch (error) {
      return row
    }
  }))
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确认删除 ID ${row.id}？`, '删除确认', { type: 'warning' })
    await deleteResource(props.resource, row.id)
    ElMessage.success('已删除')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '删除失败')
    }
  }
}

function format(value) {
  if (value === null || value === undefined || value === '') return '-'
  return String(value)
}

function formatCell(row, column, index) {
  if (props.resource === 'school-rankings' && column.prop === 'sortOrder') {
    return (page.value - 1) * pageSize.value + index + 1
  }
  return format(row[column.prop])
}

onMounted(load)
defineExpose({ load })
</script>

<style scoped>
.image-editor {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.image-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.image-file-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 32px;
  padding: 0 12px;
  border-radius: 6px;
  color: #ff6a1a;
  background: #fff6ee;
  border: 1px solid #ffd1b8;
  cursor: pointer;
  font-size: 13px;
  font-weight: 700;
}

.image-file-button input {
  display: none;
}

.image-preview {
  width: 100%;
  max-height: 180px;
  object-fit: cover;
  border-radius: 10px;
  border: 1px solid #edf0f2;
  background: #f7f8fa;
}
</style>
