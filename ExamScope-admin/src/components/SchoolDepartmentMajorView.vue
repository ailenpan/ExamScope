<template>
  <section class="dept-major-manager">
    <div class="hierarchy-toolbar">
      <div>
        <strong>二级院系与开设专业</strong>
        <span>先维护院系下的专业，再按专业维护研究方向、招生计划、名单、统计和参考书目。</span>
      </div>
      <div class="toolbar-actions">
        <el-input v-model="deptKeyword" class="search" clearable placeholder="搜索院系" @keyup.enter="loadDepartments" />
        <el-button @click="loadDepartments">查询</el-button>
        <el-button type="primary" @click="openDepartmentCreate">新增院系</el-button>
      </div>
    </div>

    <div v-loading="deptLoading" class="dept-major-body">
      <el-empty v-if="!deptLoading && departments.length === 0" description="暂无院系数据" />
      <el-collapse v-else v-model="activeDeptIds" class="dept-collapse" @change="handleDeptChange">
        <el-collapse-item v-for="dept in departments" :key="dept.id" :name="String(dept.id)">
          <template #title>
            <div class="dept-title">
              <div>
                <strong>{{ dept.deptName || `院系 #${dept.id}` }}</strong>
                <span>{{ dept.enabled === 1 ? '已启用' : '已停用' }}</span>
              </div>
              <div class="dept-title-actions" @click.stop>
                <el-button link type="primary" @click="openDepartmentEdit(dept)">编辑院系</el-button>
                <el-button link :type="dept.enabled === 1 ? 'warning' : 'success'" @click="toggleResource('departments', dept)">
                  {{ dept.enabled === 1 ? '停用' : '启用' }}
                </el-button>
                <el-button link type="danger" @click="removeResource('departments', dept, loadDepartments)">删除</el-button>
              </div>
            </div>
          </template>

          <div v-loading="isMajorLoading(dept)" class="major-zone">
            <div class="year-strip">
              <div class="year-buttons" role="tablist" aria-label="选择招生年份">
                <button
                  v-for="year in recentYears"
                  :key="year"
                  type="button"
                  :class="{ active: getSelectedYear(dept.id) === year }"
                  @click="selectYear(dept, year)"
                >
                  {{ year }}
                </button>
              </div>
              <el-button type="primary" @click="openMajorCreate(dept)">新增{{ getSelectedYear(dept.id) }}年专业</el-button>
            </div>
            <el-empty v-if="!isMajorLoading(dept) && getMajors(dept).length === 0" :description="`${getSelectedYear(dept.id)} 年暂无专业`" />
            <el-collapse v-else v-model="activeMajorIds[getMajorKey(dept)]" class="major-collapse" @change="(values) => handleMajorChange(dept, values)">
              <el-collapse-item v-for="major in getMajors(dept)" :key="major.id" :name="String(major.id)">
                <template #title>
                  <div class="major-title">
                    <div>
                      <strong>{{ major.majorName || `专业 #${major.id}` }}</strong>
                      <span>{{ major.majorCode || '未填写代码' }} · {{ major.majorDirection || '未填写专业类型' }} · {{ major.studyType || '未填写学习方式' }} · 招生 {{ format(major.enrollmentNum) }}</span>
                    </div>
                    <div class="major-title-actions" @click.stop>
                      <el-button link type="primary" @click="openMajorEdit(dept, major)">编辑专业</el-button>
                      <el-button link type="primary" @click="openDirectionCreate(dept, major)">新增研究方向</el-button>
                      <el-button link :type="major.enabled === 1 ? 'warning' : 'success'" @click="toggleResource('major-catalogs', major)">
                        {{ major.enabled === 1 ? '停用' : '启用' }}
                      </el-button>
                      <el-button link type="danger" @click="removeResource('major-catalogs', major, () => loadMajors(dept))">删除</el-button>
                    </div>
                  </div>
                </template>

                <div v-loading="isDirectionLoading(major)" class="major-detail">
                  <div class="major-base-line">
                    <span>专业基础</span>
                    <strong>{{ major.majorCode }} - {{ major.majorName }}</strong>
                    <em>{{ major.majorDirection || '未填写专业类型' }} · {{ major.studyType || '未填写学习方式' }} · 总招生人数 {{ format(major.enrollmentNum) }}</em>
                  </div>
                  <el-empty v-if="!isDirectionLoading(major) && getDirections(major).length === 0" description="暂无研究方向">
                    <el-button type="primary" @click="openDirectionCreate(dept, major)">新增研究方向</el-button>
                  </el-empty>
                  <el-collapse v-else v-model="activeDirectionIds[String(major.id)]" class="direction-collapse">
                    <el-collapse-item v-for="direction in getDirections(major)" :key="direction.id" :name="String(direction.id)">
                      <template #title>
                        <div class="direction-title">
                          <div>
                            <strong>({{ direction.directionCode || '00' }}) {{ direction.researchDir || '不区分研究方向' }}</strong>
                            <span>{{ direction.examType || '未填写考试方式' }} · 招生 {{ formatOptional(direction.enrollmentNum) }}</span>
                          </div>
                          <div class="direction-title-actions" @click.stop>
                            <el-button link type="primary" @click="openDirectionEdit(dept, major, direction)">编辑研究方向</el-button>
                            <el-button link :type="direction.enabled === 1 ? 'warning' : 'success'" @click="toggleResource('major-directions', direction)">
                              {{ direction.enabled === 1 ? '停用' : '启用' }}
                            </el-button>
                            <el-button link type="danger" @click="removeResource('major-directions', direction, () => loadDirections(major))">删除</el-button>
                          </div>
                        </div>
                      </template>

                      <el-tabs class="major-info-tabs">
                        <el-tab-pane label="专业基础">
                          <div class="major-summary">
                            <div>
                              <span>方向编号</span>
                              <strong>{{ direction.directionCode || '00' }}</strong>
                            </div>
                            <div>
                              <span>研究方向</span>
                              <strong>{{ format(direction.researchDir) }}</strong>
                            </div>
                            <div>
                              <span>招生人数</span>
                              <strong>{{ formatOptional(direction.enrollmentNum) }}</strong>
                            </div>
                            <div>
                              <span>考试方式</span>
                              <strong>{{ format(direction.examType) }}</strong>
                            </div>
                            <div class="major-summary-wide">
                              <span>所考科目</span>
                              <div class="subject-list">
                                <p>① 政治/管综：{{ format(direction.politics) }}</p>
                                <p>② 外语：{{ format(direction.foreignLang) }}</p>
                                <p>③ 专业课一：{{ format(direction.majorSubject1) }}</p>
                                <p>④ 专业课二：{{ format(direction.majorSubject2) }}</p>
                              </div>
                            </div>
                            <div class="major-summary-wide">
                              <span>备注</span>
                              <p>{{ formatRemark(direction.remarks) }}</p>
                            </div>
                            <div class="major-summary-wide">
                              <span>参考书目</span>
                              <p>{{ formatLong(direction.referenceBooks) }}</p>
                            </div>
                          </div>
                          <div class="major-base-resource">
                            <div class="major-resource-title">
                              <span>分数线</span>
                              <p>维护总分和各科分数线，总分会展示在用户端专业头部。</p>
                            </div>
                            <div class="score-line-single">
                              <div class="score-line-grid">
                                <div>
                                  <span>总分线</span>
                                  <strong>{{ scoreLineValue(direction, 'totalScore') }}</strong>
                                </div>
                                <div>
                                  <span>政治/管综线</span>
                                  <strong>{{ scoreLineValue(direction, 'politicsScore') }}</strong>
                                </div>
                                <div>
                                  <span>外语线</span>
                                  <strong>{{ scoreLineValue(direction, 'foreignLangScore') }}</strong>
                                </div>
                                <div>
                                  <span>专业课一线</span>
                                  <strong>{{ scoreLineValue(direction, 'majorSubject1Score') }}</strong>
                                </div>
                                <div>
                                  <span>专业课二线</span>
                                  <strong>{{ scoreLineValue(direction, 'majorSubject2Score') }}</strong>
                                </div>
                              </div>
                              <el-button type="primary" @click="openScoreLineEdit(dept, major, direction)">编辑分数线</el-button>
                            </div>
                          </div>
                          <div class="major-detail-actions">
                            <el-button type="primary" @click="openDirectionEdit(dept, major, direction)">编辑专业基础</el-button>
                          </div>
                        </el-tab-pane>
                        <el-tab-pane label="招生计划" lazy>
                          <ResourceTable
                            resource="enrollment-plans"
                            :fixed-params="directionFixedParams(dept, major, direction, true)"
                            :hidden-fields="['schoolId', 'deptId', 'majorCatalogId', 'researchDirectionId', 'year']"
                            :show-header="false"
                            embedded
                          />
                        </el-tab-pane>
                        <el-tab-pane label="复试名单" lazy>
                          <ResourceTable
                            resource="retest-list"
                            :fixed-params="directionFixedParams(dept, major, direction)"
                            :hidden-fields="['schoolId', 'majorCatalogId', 'researchDirectionId']"
                            :show-header="false"
                            embedded
                          />
                        </el-tab-pane>
                        <el-tab-pane label="录取名单" lazy>
                          <ResourceTable
                            resource="admission-list"
                            :fixed-params="directionFixedParams(dept, major, direction)"
                            :hidden-fields="['schoolId', 'majorCatalogId', 'researchDirectionId']"
                            :show-header="false"
                            embedded
                          />
                        </el-tab-pane>
                        <el-tab-pane label="相关统计" lazy>
                          <el-tabs class="stats-tabs">
                            <el-tab-pane label="一志愿">
                              <ResourceTable
                                resource="first-choice-stats"
                                :fixed-params="{ majorCatalogId: major.id, researchDirectionId: direction.id }"
                                :hidden-fields="['majorCatalogId', 'researchDirectionId']"
                                :show-header="false"
                                embedded
                              />
                            </el-tab-pane>
                            <el-tab-pane label="复试统计">
                              <ResourceTable
                                resource="retest-stats"
                                :fixed-params="{ majorCatalogId: major.id, researchDirectionId: direction.id }"
                                :hidden-fields="['majorCatalogId', 'researchDirectionId']"
                                :show-header="false"
                                embedded
                              />
                            </el-tab-pane>
                            <el-tab-pane label="调剂统计">
                              <ResourceTable
                                resource="adjustment-stats"
                                :fixed-params="{ majorCatalogId: major.id, researchDirectionId: direction.id }"
                                :hidden-fields="['majorCatalogId', 'researchDirectionId']"
                                :show-header="false"
                                embedded
                              />
                            </el-tab-pane>
                          </el-tabs>
                        </el-tab-pane>
                      </el-tabs>
                    </el-collapse-item>
                  </el-collapse>
                </div>
              </el-collapse-item>
            </el-collapse>
          </div>
        </el-collapse-item>
      </el-collapse>
    </div>

    <el-drawer v-model="deptDrawerOpen" :title="deptEditingId ? '编辑院系' : '新增院系'" size="520px" class="edit-drawer">
      <el-form label-position="top" :model="deptForm">
        <template v-for="field in departmentFields" :key="field.prop">
          <el-form-item :label="field.label" :required="field.required">
            <el-switch v-if="field.type === 'switch'" v-model="deptForm[field.prop]" :active-value="1" :inactive-value="0" />
            <el-input-number v-else-if="field.type === 'number'" v-model="deptForm[field.prop]" :min="0" controls-position="right" />
            <el-input v-else v-model="deptForm[field.prop]" :placeholder="field.placeholder || field.label" />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="deptDrawerOpen = false">取消</el-button>
        <el-button type="primary" :loading="deptSaving" @click="saveDepartment">保存</el-button>
      </template>
    </el-drawer>

    <el-drawer v-model="majorDrawerOpen" :title="majorEditingId ? '编辑专业' : '新增专业'" size="620px" class="edit-drawer">
      <div class="dictionary-picker">
        <div class="dictionary-picker-head">
          <div>
            <strong>专业字典匹配</strong>
            <span>选择已有专业会自动填入代码和名称；直接填写新代码保存时会自动创建字典。</span>
          </div>
          <div class="dictionary-search">
            <el-input v-model="dictionaryKeyword" clearable placeholder="搜索专业代码/名称" @keyup.enter="loadDictionaries" />
            <el-button :loading="dictionaryLoading" @click="loadDictionaries">搜索</el-button>
          </div>
        </div>
        <div v-if="dictionaryRows.length > 0" class="dictionary-options">
          <button
            v-for="item in dictionaryRows"
            :key="item.id"
            type="button"
            :class="{ active: majorForm.majorDictionaryId === item.id }"
            @click="chooseDictionary(item)"
          >
            <strong>{{ item.majorCode }}</strong>
            <span>{{ item.majorName }}</span>
          </button>
        </div>
      </div>
      <el-form label-position="top" :model="majorForm">
        <template v-for="field in majorFields" :key="field.prop">
          <el-form-item :label="field.label" :required="field.required">
            <el-switch v-if="field.type === 'switch'" v-model="majorForm[field.prop]" :active-value="1" :inactive-value="0" />
            <OptionDialogField v-else-if="field.type === 'select'" v-model="majorForm[field.prop]" :field="field" />
            <el-input-number v-else-if="field.type === 'number'" v-model="majorForm[field.prop]" :min="0" controls-position="right" />
            <el-input v-else-if="field.type === 'textarea'" v-model="majorForm[field.prop]" type="textarea" :rows="4" />
            <el-input v-else v-model="majorForm[field.prop]" :placeholder="field.placeholder || field.label" />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="majorDrawerOpen = false">取消</el-button>
        <el-button type="primary" :loading="majorSaving" @click="saveMajor">保存</el-button>
      </template>
    </el-drawer>

    <el-drawer v-model="directionDrawerOpen" :title="directionEditingId ? '编辑研究方向' : '新增研究方向'" size="620px" class="edit-drawer">
      <el-form label-position="top" :model="directionForm">
        <template v-for="field in directionFields" :key="field.prop">
          <el-form-item :label="field.label" :required="field.required">
            <el-switch v-if="field.type === 'switch'" v-model="directionForm[field.prop]" :active-value="1" :inactive-value="0" />
            <OptionDialogField v-else-if="field.type === 'select'" v-model="directionForm[field.prop]" :field="field" />
            <el-input-number v-else-if="field.type === 'number'" v-model="directionForm[field.prop]" :min="0" controls-position="right" />
            <el-input v-else-if="field.type === 'textarea'" v-model="directionForm[field.prop]" type="textarea" :rows="4" />
            <el-input v-else v-model="directionForm[field.prop]" :placeholder="field.placeholder || field.label" />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="directionDrawerOpen = false">取消</el-button>
        <el-button type="primary" :loading="directionSaving" @click="saveDirection">保存</el-button>
      </template>
    </el-drawer>

    <el-drawer v-model="scoreLineDrawerOpen" title="编辑分数线" size="520px" class="edit-drawer">
      <el-form label-position="top" :model="scoreLineForm">
        <template v-for="field in scoreLineFields" :key="field.prop">
          <el-form-item :label="field.label">
            <el-input-number v-model="scoreLineForm[field.prop]" :min="0" controls-position="right" />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="scoreLineDrawerOpen = false">取消</el-button>
        <el-button type="primary" :loading="scoreLineSaving" @click="saveScoreLine">保存</el-button>
      </template>
    </el-drawer>
  </section>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createResource, deleteResource, listResource, setResourceEnabled, updateResource } from '../api'
import { getResourceConfig } from '../resourceConfig'
import OptionDialogField from './OptionDialogField.vue'
import ResourceTable from './ResourceTable.vue'

const props = defineProps({
  school: { type: Object, required: true }
})

const school = computed(() => props.school)
const currentYear = new Date().getFullYear()
const recentYears = [currentYear, currentYear - 1, currentYear - 2]
const deptLoading = ref(false)
const deptSaving = ref(false)
const majorSaving = ref(false)
const directionSaving = ref(false)
const scoreLineSaving = ref(false)
const deptKeyword = ref('')
const departments = ref([])
const activeDeptIds = ref([])
const selectedYears = reactive({})
const majorRows = reactive({})
const directionRows = reactive({})
const scoreLineRows = reactive({})
const majorLoading = reactive({})
const directionLoading = reactive({})
const activeMajorIds = reactive({})
const activeDirectionIds = reactive({})
const deptDrawerOpen = ref(false)
const majorDrawerOpen = ref(false)
const directionDrawerOpen = ref(false)
const scoreLineDrawerOpen = ref(false)
const deptEditingId = ref(null)
const majorEditingId = ref(null)
const directionEditingId = ref(null)
const scoreLineEditingId = ref(null)
const selectedDept = ref(null)
const selectedMajor = ref(null)
const selectedDirection = ref(null)
const dictionaryKeyword = ref('')
const dictionaryLoading = ref(false)
const dictionaryRows = ref([])
const deptForm = reactive({})
const majorForm = reactive({})
const directionForm = reactive({})
const scoreLineForm = reactive({})

const departmentConfig = computed(() => getResourceConfig('departments'))
const majorConfig = computed(() => getResourceConfig('major-catalogs'))
const directionConfig = computed(() => getResourceConfig('major-directions'))
const scoreLineConfig = computed(() => getResourceConfig('score-lines'))
const scoreLineFieldProps = ['totalScore', 'politicsScore', 'foreignLangScore', 'majorSubject1Score', 'majorSubject2Score']
const departmentFields = computed(() => departmentConfig.value.fields.filter((field) => !field.readonly && field.prop !== 'schoolId'))
const majorFields = computed(() => majorConfig.value.fields.filter((field) => !field.readonly && !['schoolId', 'deptId'].includes(field.prop)))
const directionFields = computed(() => directionConfig.value.fields.filter((field) => !field.readonly && !['schoolId', 'deptId', 'majorCatalogId', 'year'].includes(field.prop)))
const scoreLineFields = computed(() => scoreLineFieldProps.map((prop) => scoreLineConfig.value.fields.find((field) => field.prop === prop)).filter(Boolean))

watch(() => props.school?.id, () => {
  departments.value = []
  activeDeptIds.value = []
  Object.keys(selectedYears).forEach((key) => delete selectedYears[key])
  Object.keys(majorRows).forEach((key) => delete majorRows[key])
  Object.keys(directionRows).forEach((key) => delete directionRows[key])
  Object.keys(scoreLineRows).forEach((key) => delete scoreLineRows[key])
  Object.keys(activeMajorIds).forEach((key) => delete activeMajorIds[key])
  Object.keys(activeDirectionIds).forEach((key) => delete activeDirectionIds[key])
  loadDepartments()
}, { immediate: true })

async function loadDepartments() {
  if (!props.school?.id) return
  deptLoading.value = true
  try {
    const data = await listResource('departments', {
      schoolId: props.school.id,
      page: 1,
      size: 200,
      keyword: deptKeyword.value
    })
    departments.value = data.records || []
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    deptLoading.value = false
  }
}

function handleDeptChange(values) {
  const ids = Array.isArray(values) ? values : [values]
  departments.value
    .filter((dept) => ids.includes(String(dept.id)) && !majorRows[getMajorKey(dept)])
    .forEach((dept) => loadMajors(dept))
}

function handleMajorChange(dept, values) {
  const ids = Array.isArray(values) ? values : [values]
  getMajors(dept)
    .filter((major) => ids.includes(String(major.id)) && !directionRows[String(major.id)])
    .forEach((major) => loadDirections(major))
}

async function loadMajors(dept) {
  if (!dept?.id) return
  const year = getSelectedYear(dept.id)
  const key = getMajorKey(dept, year)
  majorLoading[key] = true
  try {
    const data = await listResource('major-catalogs', {
      schoolId: props.school.id,
      deptId: dept.id,
      year,
      page: 1,
      size: 200
    })
    majorRows[key] = data.records || []
    if (!activeMajorIds[key]) activeMajorIds[key] = []
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    majorLoading[key] = false
  }
}

async function loadDirections(major) {
  if (!major?.id) return
  const key = String(major.id)
  directionLoading[key] = true
  try {
    const data = await listResource('major-directions', {
      schoolId: props.school.id,
      deptId: major.deptId,
      majorCatalogId: major.id,
      year: major.year,
      page: 1,
      size: 200
    })
    directionRows[key] = data.records || []
    if (!activeDirectionIds[key]) activeDirectionIds[key] = []
    await Promise.all((data.records || []).map((direction) => loadScoreLine(major, direction)))
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    directionLoading[key] = false
  }
}

function getMajors(dept) {
  return majorRows[getMajorKey(dept)] || []
}

function getDirections(major) {
  return directionRows[String(major.id)] || []
}

function getSelectedYear(deptId) {
  if (!selectedYears[deptId]) selectedYears[deptId] = recentYears[0]
  return selectedYears[deptId]
}

function getMajorKey(dept, year = getSelectedYear(dept.id)) {
  return `${dept.id}-${year}`
}

function isMajorLoading(dept) {
  return Boolean(majorLoading[getMajorKey(dept)])
}

function isDirectionLoading(major) {
  return Boolean(directionLoading[String(major.id)])
}

function selectYear(dept, year) {
  selectedYears[dept.id] = year
  const key = getMajorKey(dept, year)
  if (!activeMajorIds[key]) activeMajorIds[key] = []
  if (!majorRows[key]) loadMajors(dept)
}

function directionFixedParams(dept, major, direction, includeYear = false) {
  const params = {
    schoolId: props.school.id,
    deptId: dept.id,
    majorCatalogId: major.id,
    researchDirectionId: direction.id
  }
  if (includeYear) params.year = getSelectedYear(dept.id)
  return params
}

function scoreLineParams(major, direction) {
  return {
    schoolId: props.school.id,
    deptId: major.deptId,
    majorCatalogId: major.id,
    researchDirectionId: direction.id,
    year: major.year || getSelectedYear(major.deptId)
  }
}

async function loadScoreLine(major, direction) {
  if (!direction?.id) return
  try {
    const data = await listResource('score-lines', {
      ...scoreLineParams(major, direction),
      page: 1,
      size: 1
    })
    scoreLineRows[String(direction.id)] = (data.records || [])[0] || null
  } catch (error) {
    scoreLineRows[String(direction.id)] = null
  }
}

function scoreLineFor(direction) {
  return scoreLineRows[String(direction.id)] || null
}

function scoreLineValue(direction, prop) {
  const line = scoreLineFor(direction)
  if (!line || line[prop] === null || line[prop] === undefined || line[prop] === '') return '-'
  return String(line[prop])
}

function openScoreLineEdit(dept, major, direction) {
  selectedDept.value = dept
  selectedMajor.value = major
  selectedDirection.value = direction
  const line = scoreLineFor(direction)
  scoreLineEditingId.value = line?.id || null
  resetForm(scoreLineForm, scoreLineFields.value, line || {})
  scoreLineDrawerOpen.value = true
}

function openDepartmentCreate() {
  deptEditingId.value = null
  resetForm(deptForm, departmentFields.value, { schoolId: props.school.id })
  deptDrawerOpen.value = true
}

function openDepartmentEdit(row) {
  deptEditingId.value = row.id
  resetForm(deptForm, departmentFields.value, { ...row, schoolId: props.school.id })
  deptDrawerOpen.value = true
}

async function saveDepartment() {
  deptSaving.value = true
  try {
    const payload = serializeForm({ ...deptForm, schoolId: props.school.id }, departmentFields.value)
    if (deptEditingId.value) {
      await updateResource('departments', deptEditingId.value, payload)
    } else {
      await createResource('departments', payload)
    }
    ElMessage.success('院系已保存')
    deptDrawerOpen.value = false
    await loadDepartments()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    deptSaving.value = false
  }
}

function openMajorCreate(dept) {
  const year = getSelectedYear(dept.id)
  selectedDept.value = dept
  majorEditingId.value = null
  dictionaryKeyword.value = ''
  dictionaryRows.value = []
  resetForm(majorForm, majorFields.value, {
    schoolId: props.school.id,
    deptId: dept.id,
    year,
    enabled: 1
  })
  majorDrawerOpen.value = true
}

function openMajorEdit(dept, row) {
  selectedDept.value = dept
  majorEditingId.value = row.id
  dictionaryKeyword.value = row.majorCode || row.majorName || ''
  dictionaryRows.value = []
  resetForm(majorForm, majorFields.value, {
    ...row,
    schoolId: props.school.id,
    deptId: dept.id
  })
  majorDrawerOpen.value = true
}

function openDirectionCreate(dept, major) {
  selectedDept.value = dept
  selectedMajor.value = major
  directionEditingId.value = null
  resetForm(directionForm, directionFields.value, {
    schoolId: props.school.id,
    deptId: dept.id,
    majorCatalogId: major.id,
    year: major.year || getSelectedYear(dept.id),
    enabled: 1,
    directionCode: '00',
    researchDir: '',
    enrollmentNum: null
  })
  directionDrawerOpen.value = true
}

function openDirectionEdit(dept, major, row) {
  selectedDept.value = dept
  selectedMajor.value = major
  directionEditingId.value = row.id
  resetForm(directionForm, directionFields.value, {
    ...row,
    schoolId: props.school.id,
    deptId: dept.id,
    majorCatalogId: major.id,
    year: major.year || getSelectedYear(dept.id)
  })
  directionDrawerOpen.value = true
}

async function loadDictionaries() {
  dictionaryLoading.value = true
  try {
    const data = await listResource('major-dictionaries', {
      page: 1,
      size: 20,
      keyword: dictionaryKeyword.value || majorForm.majorCode || majorForm.majorName || ''
    })
    dictionaryRows.value = data.records || []
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    dictionaryLoading.value = false
  }
}

function chooseDictionary(item) {
  majorForm.majorDictionaryId = item.id
  majorForm.majorCode = item.majorCode
  majorForm.majorName = item.majorName
  if (item.degreeType) majorForm.majorDirection = item.degreeType
  dictionaryKeyword.value = `${item.majorCode} ${item.majorName}`
}

async function saveMajor() {
  if (!selectedDept.value) return
  majorSaving.value = true
  try {
    const payload = serializeForm({
      ...majorForm,
      schoolId: props.school.id,
      deptId: selectedDept.value.id,
      year: majorForm.year || getSelectedYear(selectedDept.value.id)
    }, majorFields.value)
    if (majorEditingId.value) {
      await updateResource('major-catalogs', majorEditingId.value, payload)
    } else {
      await createResource('major-catalogs', payload)
    }
    ElMessage.success('专业已保存')
    majorDrawerOpen.value = false
    await loadMajors(selectedDept.value)
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    majorSaving.value = false
  }
}

async function saveDirection() {
  if (!selectedDept.value || !selectedMajor.value) return
  directionSaving.value = true
  try {
    const payload = serializeForm({
      ...directionForm,
      schoolId: props.school.id,
      deptId: selectedDept.value.id,
      majorCatalogId: selectedMajor.value.id,
      year: selectedMajor.value.year || getSelectedYear(selectedDept.value.id)
    }, directionFields.value)
    if (directionEditingId.value) {
      await updateResource('major-directions', directionEditingId.value, payload)
    } else {
      await createResource('major-directions', payload)
    }
    ElMessage.success('研究方向已保存')
    directionDrawerOpen.value = false
    await loadDirections(selectedMajor.value)
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    directionSaving.value = false
  }
}

async function saveScoreLine() {
  if (!selectedMajor.value || !selectedDirection.value) return
  scoreLineSaving.value = true
  try {
    const payload = serializeForm({
      ...scoreLineForm,
      ...scoreLineParams(selectedMajor.value, selectedDirection.value),
      enabled: 1
    }, [
      ...scoreLineFields.value,
      { prop: 'schoolId' },
      { prop: 'deptId' },
      { prop: 'majorCatalogId' },
      { prop: 'researchDirectionId' },
      { prop: 'year' },
      { prop: 'enabled' }
    ])
    const saved = scoreLineEditingId.value
      ? await updateResource('score-lines', scoreLineEditingId.value, payload)
      : await createResource('score-lines', payload)
    scoreLineRows[String(selectedDirection.value.id)] = saved
    scoreLineEditingId.value = saved.id
    ElMessage.success('分数线已保存')
    scoreLineDrawerOpen.value = false
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    scoreLineSaving.value = false
  }
}

async function toggleResource(resource, row) {
  try {
    const next = row.enabled === 1 ? 0 : 1
    await setResourceEnabled(resource, row.id, next)
    row.enabled = next
    ElMessage.success(next === 1 ? '已启用' : '已停用')
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function removeResource(resource, row, afterRemove) {
  try {
    await ElMessageBox.confirm(`确认删除 ID ${row.id}？`, '删除确认', { type: 'warning' })
    await deleteResource(resource, row.id)
    ElMessage.success('已删除')
    await afterRemove()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '删除失败')
    }
  }
}

function resetForm(target, fields, source = {}) {
  Object.keys(target).forEach((key) => delete target[key])
  fields.forEach((field) => {
    const rawValue = Object.prototype.hasOwnProperty.call(source, field.prop) ? source[field.prop] : defaultValue(field)
    target[field.prop] = normalizeFieldValue(field, rawValue)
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

function serializeForm(source, fields) {
  const payload = { ...source }
  fields.forEach((field) => {
    if (field.multiple && Array.isArray(payload[field.prop])) {
      payload[field.prop] = payload[field.prop].join(' ')
    }
  })
  return payload
}

function format(value) {
  if (value === null || value === undefined || value === '') return '-'
  return String(value)
}

function formatOptional(value) {
  if (value === null || value === undefined || value === '') return '不确定'
  return String(value)
}

function formatLong(value) {
  if (value === null || value === undefined || value === '') return '暂无参考书目信息'
  return String(value)
}

function formatRemark(value) {
  if (value === null || value === undefined || value === '') return '暂无备注信息'
  return String(value)
}
</script>

<style scoped>
.dictionary-picker {
  margin-bottom: 18px;
  padding: 14px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #f8fafc;
}

.dictionary-picker-head {
  display: flex;
  gap: 14px;
  align-items: flex-start;
  justify-content: space-between;
}

.dictionary-picker-head strong,
.dictionary-picker-head span {
  display: block;
}

.dictionary-picker-head span {
  margin-top: 4px;
  color: #64748b;
  font-size: 13px;
}

.dictionary-search {
  display: flex;
  gap: 8px;
  min-width: 280px;
}

.dictionary-options {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.dictionary-options button {
  min-width: 150px;
  padding: 8px 10px;
  text-align: left;
  border: 1px solid #dbe2ea;
  border-radius: 8px;
  background: #fff;
  color: #334155;
  cursor: pointer;
  transition: border-color .18s ease, background .18s ease, color .18s ease;
}

.dictionary-options button strong,
.dictionary-options button span {
  display: block;
}

.dictionary-options button span {
  margin-top: 3px;
  color: #64748b;
  font-size: 12px;
}

.dictionary-options button.active,
.dictionary-options button:hover {
  border-color: #ff6a1a;
  background: #fff7ed;
  color: #c2410c;
}

.major-base-line {
  display: grid;
  grid-template-columns: auto 1fr auto;
  gap: 10px;
  align-items: center;
  margin-bottom: 14px;
  padding: 12px 14px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #f8fafc;
}

.major-base-line span {
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
}

.major-base-line strong {
  color: #0f172a;
}

.major-base-line em {
  color: #64748b;
  font-style: normal;
  font-size: 13px;
}

.direction-title {
  display: flex;
  width: 100%;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.direction-title strong,
.direction-title span {
  display: block;
}

.direction-title span {
  margin-top: 3px;
  color: #64748b;
  font-size: 13px;
}

.direction-title-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.major-base-resource {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #e5e7eb;
}

.major-resource-title {
  margin-bottom: 10px;
}

.major-resource-title span {
  display: block;
  color: #0f172a;
  font-size: 15px;
  font-weight: 800;
}

.major-resource-title p {
  margin: 4px 0 0;
  color: #64748b;
  font-size: 13px;
}

.score-line-single {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.score-line-grid {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 12px;
}

.score-line-grid div {
  min-height: 76px;
  padding: 14px 16px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #f8fafc;
}

.score-line-grid span,
.score-line-grid strong {
  display: block;
}

.score-line-grid span {
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
}

.score-line-grid strong {
  margin-top: 10px;
  color: #0f172a;
  font-size: 18px;
}
</style>
