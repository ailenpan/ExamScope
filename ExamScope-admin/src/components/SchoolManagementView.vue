<template>
  <section v-if="!selectedSchool" class="view fade-in">
    <ResourceTable
      resource="schools"
      primary-action="select"
      primary-action-label="编辑"
      @select="openSchool"
    />
  </section>

  <section v-else class="view fade-in school-editor">
    <div class="school-editor-head">
      <el-button class="back-link" @click="backToList">← 返回院校列表</el-button>
      <div class="school-editor-title">
        <p>院校专属编辑区</p>
        <h2>{{ selectedSchool.schoolName || selectedSchool.schoolCode || `院校 #${selectedSchool.id}` }}</h2>
        <span>{{ selectedSchool.region || '未填写地区' }} · {{ selectedSchool.schoolTypeText || selectedSchool.schoolCategory || '未填写类型' }}</span>
      </div>
      <el-tag :type="selectedSchool.enabled === 1 ? 'success' : 'info'">
        {{ selectedSchool.enabled === 1 ? '已启用' : '已停用' }}
      </el-tag>
    </div>

    <el-tabs v-model="activeTab" class="school-tabs">
      <el-tab-pane label="基础信息" name="basic">
        <div class="basic-panel">
          <div class="section-title">
            <strong>院校基础信息</strong>
            <span>这些字段决定用户端院校列表的核心展示。</span>
          </div>
          <el-form class="basic-form" label-position="top" :model="basicForm">
            <template v-for="field in basicSchoolFields" :key="field.prop">
              <el-form-item :label="field.label" :required="field.required">
                <el-switch v-if="field.type === 'switch'" v-model="basicForm[field.prop]" :active-value="1" :inactive-value="0" />
                <OptionDialogField v-else-if="field.type === 'select'" v-model="basicForm[field.prop]" :field="field" />
                <el-input-number
                  v-else-if="field.type === 'number'"
                  v-model="basicForm[field.prop]"
                  :min="0"
                  :disabled="field.readonly"
                  controls-position="right"
                />
                <el-input v-else-if="field.type === 'textarea'" v-model="basicForm[field.prop]" type="textarea" :rows="4" :disabled="field.readonly" />
                <el-input v-else v-model="basicForm[field.prop]" :placeholder="field.placeholder || field.label" :disabled="field.readonly" />
              </el-form-item>
            </template>
          </el-form>
          <div class="basic-actions">
            <el-button @click="resetBasicForm(selectedSchool)">重置</el-button>
            <el-button type="primary" :loading="savingBasic" @click="saveBasic">保存基础信息</el-button>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane v-for="section in schoolSections" :key="section.name" :label="section.label" :name="section.name" lazy>
        <div class="section-title">
          <strong>{{ section.label }}</strong>
          <div v-if="section.resource === 'school-profiles'" class="section-title-actions">
            <template v-if="profileEditing">
              <el-button @click="cancelProfileEdit">取消</el-button>
              <el-button type="primary" :loading="profileSaving" @click="saveProfile">保存</el-button>
            </template>
            <el-button
              v-else
              class="profile-edit-button"
              type="primary"
              :disabled="profileLoading"
              @click="startProfileEdit"
            >
              编辑
            </el-button>
          </div>
          <div v-else-if="section.resource === 'school-facts'" class="section-title-actions">
            <el-button type="primary" :loading="factsSaving" :disabled="factsLoading" @click="saveFacts">保存指标</el-button>
          </div>
          <span v-else>{{ section.description }}</span>
        </div>
        <div v-if="section.resource === 'school-profiles'" v-loading="profileLoading" class="profile-detail">
          <el-empty v-if="!profileLoading && profileRows.length === 0" description="暂无院校资料" />
          <template v-else>
            <article v-for="profile in profileRows" :key="profile.id" class="profile-card">
              <dl class="profile-grid">
                <div
                  v-for="field in profileFields"
                  :key="field.prop"
                  :class="['profile-item', { 'profile-item--wide': field.type === 'textarea' }]"
                >
                  <dt class="profile-label">{{ field.label }}</dt>
                  <dd class="profile-value" :class="{ 'profile-value--multiline': field.type === 'textarea' }">
                    <template v-if="profileEditing">
                      <el-input
                        v-if="field.type === 'textarea'"
                        v-model="profileForms[profile.id][field.prop]"
                        type="textarea"
                        :rows="5"
                      />
                      <div v-else-if="field.type === 'image'" class="profile-image-editor">
                        <el-input v-model="profileForms[profile.id][field.prop]" :placeholder="field.label" />
                        <label class="profile-file-button">
                          选择
                          <input type="file" accept="image/*" @change="(event) => selectProfileImage(event, profile, field.prop)" />
                        </label>
                        <img
                          v-if="profileForms[profile.id][field.prop]"
                          class="profile-image-preview"
                          :src="resolveAssetUrl(profileForms[profile.id][field.prop])"
                          :alt="field.label"
                        />
                      </div>
                      <el-input v-else v-model="profileForms[profile.id][field.prop]" :placeholder="field.label" />
                    </template>
                    <template v-else-if="field.type === 'image'">
                      <div v-if="profile[field.prop]" class="profile-image-view">
                        <img class="profile-image-preview" :src="resolveAssetUrl(profile[field.prop])" :alt="field.label" />
                        <a class="profile-link" :href="resolveAssetUrl(profile[field.prop])" target="_blank" rel="noreferrer">查看图片</a>
                      </div>
                      <span v-else>-</span>
                    </template>
                    <a
                      v-else-if="field.type === 'url' && profile[field.prop]"
                      class="profile-link"
                      :href="profile[field.prop]"
                      target="_blank"
                      rel="noreferrer"
                    >
                      {{ profile[field.prop] }}
                    </a>
                    <span v-else>{{ formatProfileValue(profile[field.prop]) }}</span>
                  </dd>
                </div>
              </dl>
            </article>
          </template>
        </div>
        <div v-else-if="section.resource === 'school-facts'" v-loading="factsLoading" class="facts-table">
          <div class="facts-table-row facts-table-head">
            <span>ID</span>
            <span>指标名</span>
            <span>指标值</span>
            <span>单位</span>
          </div>
          <div v-for="(fact, index) in fixedFacts" :key="fact.key" class="facts-table-row">
            <span>{{ index + 1 }}</span>
            <span>{{ fact.label }}</span>
            <span>
              <el-input-number
                v-model="factsForm[fact.key]"
                class="fact-number-input"
                :min="0"
                :step="1"
                controls-position="right"
              />
            </span>
            <span>{{ fact.unit }}</span>
          </div>
        </div>
        <SchoolDepartmentMajorView
          v-else-if="section.resource === 'department-majors'"
          :school="selectedSchool"
        />
        <AdjustmentNoticeManager
          v-else-if="section.resource === 'adjustment-notices'"
          :school="selectedSchool"
        />
        <ResourceTable
          v-else
          :resource="section.resource"
          :fixed-params="{ schoolId: selectedSchool.id }"
          :hidden-fields="['schoolId']"
          :show-header="false"
          embedded
        />
      </el-tab-pane>
    </el-tabs>
  </section>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { API_BASE, createResource, getResource, listResource, updateResource, uploadAdminFile } from '../api'
import { getResourceConfig } from '../resourceConfig'
import OptionDialogField from './OptionDialogField.vue'
import ResourceTable from './ResourceTable.vue'
import SchoolDepartmentMajorView from './SchoolDepartmentMajorView.vue'
import AdjustmentNoticeManager from './AdjustmentNoticeManager.vue'

const selectedSchool = ref(null)
const activeTab = ref('basic')
const savingBasic = ref(false)
const profileLoading = ref(false)
const profileSaving = ref(false)
const profileEditing = ref(false)
const profileRows = ref([])
const profileLoadedSchoolId = ref(null)
const factsLoading = ref(false)
const factsSaving = ref(false)
const factsRows = ref([])
const factsLoadedSchoolId = ref(null)
const basicForm = reactive({})
const profileForms = reactive({})
const factsForm = reactive({})

const schoolSections = [
  { name: 'profile', label: '院校资料', resource: 'school-profiles', description: '简介、官网、联系方式、校徽和封面等详情展示内容。' },
  { name: 'rankings', label: '排名标签', resource: 'school-rankings', description: '维护院校详情页中的排名和标签化指标。' },
  { name: 'media', label: '媒体资源', resource: 'school-media', description: '维护院校图文、视频和封面资源。' },
  { name: 'facts', label: '基础指标', resource: 'school-facts', description: '维护院校详情页中的基础数据指标。' },
  { name: 'subjects', label: '开设学科', resource: 'school-subjects', description: '维护学科名称、评估结果和博士点情况。' },
  { name: 'notices', label: '院校公告', resource: 'school-notices', description: '维护院校详情页公告内容，正文支持 Markdown。' },
  { name: 'adjustments', label: '调剂信息', resource: 'adjustment-notices', description: '维护该院校面向用户端展示的调剂公告、名额和参考分数线。' },
  { name: 'campus', label: '校区地址', resource: 'campus-addresses', description: '维护校区名称和详细地址。' },
  { name: 'departments', label: '院系管理', resource: 'department-majors', description: '维护该院校开设的二级院系、专业和招生信息。' }
]

const schoolConfig = computed(() => getResourceConfig('schools'))
const basicSchoolFields = computed(() => schoolConfig.value.fields.filter((field) => field.prop !== 'id' && field.prop !== 'enabled'))
const profileFields = [
  { prop: 'englishName', label: '英文名' },
  { prop: 'contactPhone', label: '联系电话' },
  { prop: 'officialWebsite', label: '官网 URL', type: 'url' },
  { prop: 'graduateAdmissionUrl', label: '研招网 URL', type: 'url' },
  { prop: 'logoUrl', label: '校徽', type: 'image' },
  { prop: 'coverUrl', label: '封面', type: 'image' },
  { prop: 'intro', label: '简介', type: 'textarea' }
]
profileFields.unshift({ prop: 'shortName', label: '简称' })
profileFields.push({ prop: 'sourceUrl', label: '来源 URL', type: 'url' })
const fixedFacts = [
  { key: 'founded_year', label: '建校时间', unit: '年' },
  { key: 'campus_area', label: '占地面积', unit: '亩' },
  { key: 'national_key_disciplines', label: '国家重点学科', unit: '个' },
  { key: 'key_labs', label: '重点实验室', unit: '个' },
  { key: 'doctor_points', label: '博士点', unit: '个' },
  { key: 'master_points', label: '硕士点', unit: '个' }
].map((item, index) => ({ ...item, sortOrder: index + 1 }))

watch(activeTab, (tab) => {
  if (tab === 'basic') {
    refreshSelectedSchool()
  } else if (tab === 'profile') {
    loadProfile()
  } else if (tab === 'facts') {
    loadFacts()
  }
})

function openSchool(row) {
  selectedSchool.value = { ...row }
  activeTab.value = 'basic'
  profileRows.value = []
  profileLoadedSchoolId.value = null
  profileEditing.value = false
  factsRows.value = []
  factsLoadedSchoolId.value = null
  resetProfileForms()
  resetFactsForm()
  resetBasicForm(row)
}

function backToList() {
  selectedSchool.value = null
  profileRows.value = []
  profileLoadedSchoolId.value = null
  profileEditing.value = false
  factsRows.value = []
  factsLoadedSchoolId.value = null
  resetProfileForms()
  resetFactsForm()
}

function resetBasicForm(row = {}) {
  Object.keys(basicForm).forEach((key) => delete basicForm[key])
  basicSchoolFields.value.forEach((field) => {
    basicForm[field.prop] = normalizeFieldValue(field, row[field.prop] ?? defaultValue(field))
  })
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

function serializeBasicForm() {
  const payload = {}
  schoolConfig.value.fields.forEach((field) => {
    if (field.readonly || field.prop === 'enabled') return
    payload[field.prop] = basicForm[field.prop]
    if (field.multiple && Array.isArray(payload[field.prop])) {
      payload[field.prop] = payload[field.prop].join(' ')
    }
  })
  return payload
}

async function saveBasic() {
  if (!selectedSchool.value) return
  savingBasic.value = true
  try {
    const saved = await updateResource('schools', selectedSchool.value.id, serializeBasicForm())
    selectedSchool.value = { ...selectedSchool.value, ...saved }
    resetBasicForm(selectedSchool.value)
    ElMessage.success('院校基础信息已保存')
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    savingBasic.value = false
  }
}

async function refreshSelectedSchool() {
  if (!selectedSchool.value?.id) return
  try {
    const latest = await getResource('schools', selectedSchool.value.id)
    selectedSchool.value = { ...selectedSchool.value, ...latest }
    resetBasicForm(selectedSchool.value)
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function loadProfile() {
  if (!selectedSchool.value || profileLoadedSchoolId.value === selectedSchool.value.id) return
  profileLoading.value = true
  try {
    const data = await listResource('school-profiles', {
      schoolId: selectedSchool.value.id,
      page: 1,
      size: 100
    })
    const records = data.records || []
    profileRows.value = records.length > 0 ? [records[0]] : [emptyProfile()]
    profileLoadedSchoolId.value = selectedSchool.value.id
    if (profileEditing.value) {
      resetProfileForms()
    }
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    profileLoading.value = false
  }
}

function startProfileEdit() {
  resetProfileForms()
  profileEditing.value = true
}

function cancelProfileEdit() {
  profileEditing.value = false
  resetProfileForms()
}

function emptyProfile() {
  const profile = {
    id: null,
    schoolId: selectedSchool.value?.id || '',
    enabled: 1
  }
  profileFields.forEach((field) => {
    profile[field.prop] = ''
  })
  return profile
}

function resetProfileForms() {
  Object.keys(profileForms).forEach((key) => delete profileForms[key])
  profileRows.value.forEach((row) => {
    profileForms[row.id] = {}
    profileFields.forEach((field) => {
      profileForms[row.id][field.prop] = row[field.prop] ?? ''
    })
  })
}

async function saveProfile() {
  if (!selectedSchool.value) return
  profileSaving.value = true
  try {
    const row = profileRows.value[0] || emptyProfile()
    const payload = {
      ...profileForms[row.id],
      schoolId: selectedSchool.value.id,
      enabled: 1
    }
    const saved = row.id
      ? await updateResource('school-profiles', row.id, payload)
      : await createResource('school-profiles', payload)
    profileRows.value = [saved]
    profileEditing.value = false
    resetProfileForms()
    ElMessage.success('院校资料已保存')
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    profileSaving.value = false
  }
}

async function selectProfileImage(event, profile, prop) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.error('请选择图片文件')
    return
  }
  try {
    const data = await uploadAdminFile(file)
    profileForms[profile.id][prop] = data.url
    ElMessage.success('图片已选择')
  } catch (error) {
    ElMessage.error(error.message)
  }
}

function resolveAssetUrl(value) {
  if (!value) return ''
  if (/^(https?:)?\/\//.test(value) || value.startsWith('data:') || value.startsWith('blob:')) return value
  if (value.startsWith('/')) return `${API_BASE}${value}`
  return value
}

function formatProfileValue(value) {
  if (value === null || value === undefined || value === '') return '-'
  return String(value)
}

async function loadFacts() {
  if (!selectedSchool.value || factsLoadedSchoolId.value === selectedSchool.value.id) return
  factsLoading.value = true
  try {
    const data = await listResource('school-facts', {
      schoolId: selectedSchool.value.id,
      page: 1,
      size: 100
    })
    factsRows.value = (data.records || []).filter((row) => fixedFacts.some((fact) => fact.key === row.factKey))
    factsLoadedSchoolId.value = selectedSchool.value.id
    resetFactsForm()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    factsLoading.value = false
  }
}

function resetFactsForm() {
  Object.keys(factsForm).forEach((key) => delete factsForm[key])
  const rowMap = new Map(factsRows.value.map((row) => [row.factKey, row]))
  fixedFacts.forEach((fact) => {
    factsForm[fact.key] = toNumber(rowMap.get(fact.key)?.factValue)
  })
}

function toNumber(value) {
  if (value === null || value === undefined || value === '') return 0
  const number = Number(value)
  return Number.isFinite(number) ? number : 0
}

async function saveFacts() {
  if (!selectedSchool.value) return
  factsSaving.value = true
  try {
    const rowMap = new Map(factsRows.value.map((row) => [row.factKey, row]))
    const savedRows = await Promise.all(fixedFacts.map((fact) => {
      const payload = {
        schoolId: selectedSchool.value.id,
        factKey: fact.key,
        factLabel: fact.label,
        factValue: String(toNumber(factsForm[fact.key])),
        unit: fact.unit,
        sortOrder: fact.sortOrder,
        enabled: 1
      }
      const existing = rowMap.get(fact.key)
      return existing ? updateResource('school-facts', existing.id, payload) : createResource('school-facts', payload)
    }))
    factsRows.value = savedRows
    factsLoadedSchoolId.value = selectedSchool.value.id
    resetFactsForm()
    ElMessage.success('基础指标已保存')
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    factsSaving.value = false
  }
}
</script>
