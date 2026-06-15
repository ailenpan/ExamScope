<template>
  <section class="adjustment-manager">
    <div class="section-toolbar adjustment-toolbar">
      <el-input
        v-model="keyword"
        class="search"
        clearable
        placeholder="搜索专业代码、专业名称或正文"
        @keyup.enter="search"
      />
      <el-button @click="search">查询</el-button>
      <el-button type="primary" @click="openCreate">新增</el-button>
    </div>

    <el-table v-loading="loading" class="data-table" :data="rows" row-key="id">
      <el-table-column label="招生专业" min-width="230">
        <template #default="{ row }">
          <div class="major-cell">
            <strong>{{ majorTitle(row) }}</strong>
            <span>{{ majorMeta(row) }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="quota" label="名额" width="100">
        <template #default="{ row }">{{ formatNumber(row.quota) }}</template>
      </el-table-column>
      <el-table-column prop="minScore" label="参考线" width="110">
        <template #default="{ row }">{{ formatNumber(row.minScore) }}</template>
      </el-table-column>
      <el-table-column prop="published" label="发布" width="90">
        <template #default="{ row }">
          <el-switch :model-value="row.published === 1" @change="(value) => togglePublished(row, value)" />
        </template>
      </el-table-column>
      <el-table-column prop="enabled" label="启用" width="90">
        <template #default="{ row }">
          <el-switch :model-value="row.enabled === 1" @change="(value) => toggleEnabled(row, value)" />
        </template>
      </el-table-column>
      <el-table-column prop="updateTime" label="更新时间" width="170">
        <template #default="{ row }">{{ format(row.updateTime || row.createTime) }}</template>
      </el-table-column>
      <el-table-column fixed="right" label="操作" width="160">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <span>共 {{ total }} 条</span>
      <el-pagination layout="prev, pager, next" :total="total" :page-size="pageSize" v-model:current-page="page" @current-change="loadNotices" />
    </div>

    <el-drawer v-model="drawerOpen" :title="editingId ? '编辑调剂信息' : '新增调剂信息'" size="560px" class="edit-drawer">
      <el-alert
        v-if="majors.length === 0"
        class="major-empty-alert"
        title="当前院校暂无招生专业，请先在“院系管理”中维护招生专业。"
        type="warning"
        :closable="false"
      />
      <el-form label-position="top" :model="form">
        <el-form-item label="招生专业" required>
          <el-select
            v-model="form.majorCatalogId"
            class="full-control"
            filterable
            clearable
            :disabled="majors.length === 0"
            placeholder="请选择本院校招生专业"
          >
            <el-option
              v-for="major in majors"
              :key="major.id"
              :label="majorOptionLabel(major)"
              :value="major.id"
            >
              <div class="major-option">
                <strong>{{ major.majorCode || '未填代码' }} {{ major.majorName || '未命名专业' }}</strong>
                <span>{{ major.year || '未填年份' }} / {{ major.studyType || '未填学习方式' }}</span>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="名额">
          <el-input-number v-model="form.quota" :min="0" controls-position="right" />
        </el-form-item>
        <el-form-item label="参考分数线">
          <el-input-number v-model="form.minScore" :min="0" :precision="2" controls-position="right" />
        </el-form-item>
        <el-form-item label="发布">
          <el-switch v-model="form.published" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" controls-position="right" />
        </el-form-item>
        <el-form-item label="正文">
          <el-input v-model="form.content" type="textarea" :rows="7" placeholder="填写调剂要求、联系方式、备注等正文内容" />
        </el-form-item>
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
import { createResource, deleteResource, listResource, setResourceEnabled, updateResource } from '../api'

const props = defineProps({
  school: { type: Object, required: true }
})

const loading = ref(false)
const majorLoading = ref(false)
const saving = ref(false)
const rows = ref([])
const majors = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const drawerOpen = ref(false)
const editingId = ref(null)
const form = reactive({})

const majorMap = computed(() => new Map(majors.value.map((major) => [Number(major.id), major])))

watch(() => props.school?.id, async () => {
  page.value = 1
  keyword.value = ''
  drawerOpen.value = false
  await loadAll()
})

onMounted(loadAll)

async function loadAll() {
  if (!props.school?.id) return
  await Promise.all([loadMajors(), loadNotices()])
}

async function loadMajors() {
  if (!props.school?.id) return
  majorLoading.value = true
  try {
    const data = await listResource('major-catalogs', {
      schoolId: props.school.id,
      page: 1,
      size: 500
    })
    majors.value = (data.records || []).sort(compareMajor)
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    majorLoading.value = false
  }
}

async function loadNotices() {
  if (!props.school?.id) return
  loading.value = true
  try {
    const data = await listResource('adjustment-notices', {
      schoolId: props.school.id,
      page: page.value,
      size: pageSize.value,
      keyword: keyword.value
    })
    rows.value = data.records || []
    total.value = data.total || 0
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  loadNotices()
}

function openCreate() {
  editingId.value = null
  resetForm({
    majorCatalogId: '',
    quota: 0,
    minScore: 0,
    published: 1,
    enabled: 1,
    sortOrder: total.value + 1,
    content: ''
  })
  drawerOpen.value = true
  if (majors.value.length === 0 && !majorLoading.value) {
    loadMajors()
  }
}

function openEdit(row) {
  editingId.value = row.id
  resetForm(row)
  drawerOpen.value = true
  if (majors.value.length === 0 && !majorLoading.value) {
    loadMajors()
  }
}

function resetForm(source = {}) {
  Object.keys(form).forEach((key) => delete form[key])
  Object.assign(form, {
    majorCatalogId: source.majorCatalogId || '',
    quota: toNumber(source.quota),
    minScore: toNumber(source.minScore),
    published: source.published ?? 1,
    enabled: source.enabled ?? 1,
    sortOrder: toNumber(source.sortOrder),
    content: source.content || ''
  })
}

async function save() {
  const major = majorMap.value.get(Number(form.majorCatalogId))
  if (!major) {
    ElMessage.warning('请选择本院校招生专业')
    return
  }
  saving.value = true
  try {
    const payload = {
      schoolId: props.school.id,
      majorCatalogId: major.id,
      researchDirectionId: null,
      title: buildTitle(major),
      quota: toNumber(form.quota),
      minScore: toNumber(form.minScore),
      studyType: major.studyType || '',
      published: form.published ?? 1,
      enabled: form.enabled ?? 1,
      sortOrder: toNumber(form.sortOrder),
      content: form.content || ''
    }
    if (editingId.value) {
      await updateResource('adjustment-notices', editingId.value, payload)
    } else {
      await createResource('adjustment-notices', payload)
    }
    ElMessage.success('调剂信息已保存')
    drawerOpen.value = false
    await loadNotices()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    saving.value = false
  }
}

async function togglePublished(row, value) {
  try {
    const nextValue = value ? 1 : 0
    await updateResource('adjustment-notices', row.id, { published: nextValue })
    row.published = nextValue
    ElMessage.success('发布状态已更新')
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function toggleEnabled(row, value) {
  try {
    const nextValue = value ? 1 : 0
    await setResourceEnabled('adjustment-notices', row.id, nextValue)
    row.enabled = nextValue
    ElMessage.success(nextValue === 1 ? '已启用' : '已停用')
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确认删除「${majorTitle(row)}」的调剂信息？`, '删除确认', { type: 'warning' })
    await deleteResource('adjustment-notices', row.id)
    ElMessage.success('已删除')
    await loadNotices()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '删除失败')
    }
  }
}

function majorFor(row) {
  return majorMap.value.get(Number(row.majorCatalogId)) || null
}

function majorTitle(row) {
  const major = majorFor(row)
  if (!major) return '未关联专业'
  return `${major.majorCode || '未填代码'} ${major.majorName || '未命名专业'}`
}

function majorMeta(row) {
  const major = majorFor(row)
  if (!major) return '请编辑后重新选择本院校招生专业'
  return `${major.year || '未填年份'} / ${major.majorDirection || '未填专业类型'} / ${major.studyType || '未填学习方式'}`
}

function majorOptionLabel(major) {
  return `${major.year || '未填年份'} / ${major.majorCode || '未填代码'} / ${major.majorName || '未命名专业'} / ${major.studyType || '未填学习方式'}`
}

function buildTitle(major) {
  const name = [major.majorCode, major.majorName].filter(Boolean).join(' ')
  return `${name || '招生专业'}调剂信息`
}

function compareMajor(a, b) {
  const yearDiff = toNumber(b.year) - toNumber(a.year)
  if (yearDiff !== 0) return yearDiff
  return majorOptionLabel(a).localeCompare(majorOptionLabel(b), 'zh-Hans-CN')
}

function toNumber(value) {
  if (value === null || value === undefined || value === '') return 0
  const number = Number(value)
  return Number.isFinite(number) ? number : 0
}

function format(value) {
  if (value === null || value === undefined || value === '') return '-'
  return String(value)
}

function formatNumber(value) {
  const number = Number(value)
  if (!Number.isFinite(number) || number === 0) return '-'
  return String(value)
}
</script>

<style scoped>
.adjustment-manager {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.adjustment-toolbar {
  margin-bottom: 0;
}

.major-cell strong,
.major-cell span {
  display: block;
}

.major-cell strong {
  color: #0f172a;
  font-weight: 800;
}

.major-cell span {
  margin-top: 4px;
  color: #64748b;
  font-size: 12px;
}

.full-control {
  width: 100%;
}

.major-option {
  display: flex;
  min-height: 34px;
  flex-direction: column;
  justify-content: center;
}

.major-option strong {
  color: #0f172a;
  font-size: 13px;
  font-weight: 800;
}

.major-option span {
  color: #64748b;
  font-size: 12px;
}

.major-empty-alert {
  margin-bottom: 16px;
}
</style>
