export const navGroups = [
  {
    title: '概览',
    items: [{ key: 'dashboard', label: '数据看板', icon: 'Gauge' }]
  },
  {
    title: '院校数据',
    items: [
      { key: 'schools', label: '院校管理', icon: 'School' },
      { key: 'school-profiles', label: '院校资料', icon: 'PanelTop' },
      { key: 'school-rankings', label: '排名标签', icon: 'Trophy' },
      { key: 'school-media', label: '媒体资源', icon: 'Image' },
      { key: 'school-facts', label: '基础指标', icon: 'Sparkles' },
      { key: 'campus-addresses', label: '校区地址', icon: 'MapPin' },
      { key: 'school-subjects', label: '开设学科', icon: 'BookOpen' }
    ]
  },
  {
    title: '运营与账号',
    items: [
      { key: 'adjustment-notices', label: '调剂信息', icon: 'Megaphone' },
      { key: 'home-banners', label: '首页 Banner', icon: 'GalleryHorizontalEnd' },
      { key: 'notices', label: '公告维护', icon: 'Bell' },
      { key: 'app-users', label: '用户账号', icon: 'UserRound' },
      { key: 'admin-users', label: '管理员', icon: 'ShieldCheck' }
    ]
  }
]

const labels = {
  schoolId: '院校ID',
  majorCatalogId: '专业目录ID',
  researchDirectionId: '研究方向ID',
  directionCode: '方向编号',
  majorDictionaryId: '专业字典ID',
  schoolCount: '开设学校数',
  deptId: '院系ID',
  deptCode: '院系代码',
  deptName: '院系名称',
  code: '代码',
  name: '名称',
  degreeType: '学位类别',
  parentCode: '父级代码',
  levelNum: '层级',
  sortOrder: '排序',
  rankingName: '排名名称',
  rankingValue: '排名值',
  rankingYear: '排名年份',
  mediaType: '媒体类型',
  mediaUrl: '媒体URL',
  coverUrl: '封面URL',
  title: '标题',
  factKey: '指标键',
  factLabel: '指标名',
  factValue: '指标值',
  unit: '单位',
  campusName: '校区名称',
  address: '地址',
  subjectCode: '学科代码',
  subjectName: '学科名称',
  evaluation: '评估',
  doctoralFlag: '博士点',
  applyCount: '报考人数',
  planTotal: '计划总数',
  recommendExemptNum: '推免人数',
  unifiedExamNum: '统考人数',
  durationYears: '学制',
  tuition: '学费',
  totalScore: '总分线',
  politicsScore: '政治/管综线',
  foreignLangScore: '外语线',
  majorSubject1Score: '专业课一线',
  majorSubject2Score: '专业课二线',
  scoreType: '分数线类型',
  firstChoiceNum: '一志愿录取',
  adjustmentNum: '调剂录取',
  maxScore: '最高分',
  minScore: '最低分',
  avgScore: '平均分',
  adjAdmissionNum: '调剂录取',
  adjMaxScore: '调剂最高分',
  adjMinScore: '调剂最低分',
  adjAvgScore: '调剂平均分',
  retestPeopleCount: '复试人数',
  candidateNo: '准考证号',
  candidateName: '考生姓名',
  politicsMgt: '政治/管综',
  preliminaryScore: '初试总分',
  specialPlan: '专项计划',
  candidateType: '考生类别',
  quota: '名额',
  majorCode: '专业代码',
  majorName: '专业名称',
  majorDirection: '专业类型',
  researchDir: '研究方向',
  enrollmentNum: '招生人数',
  examType: '考试方式',
  politics: '政治/管综',
  foreignLang: '外语',
  majorSubject1: '专业课一',
  majorSubject2: '专业课二',
  referenceBooks: '参考书目',
  studyType: '学习方式',
  published: '发布',
  subtitle: '副标题',
  imageUrl: '图片URL',
  linkTarget: '跳转路径',
  themeColor: '主题色',
  rankingType: '热榜类型',
  metricLabel: '指标名',
  metricValue: '指标值',
  targetId: '目标ID',
  summary: '摘要',
  content: '内容',
  markdownContent: 'Markdown 内容',
  publishTime: '发布时间',
  openid: 'OpenID',
  nickname: '昵称',
  avatarUrl: '头像URL',
  prelimPolitics: '政治/管综',
  prelimEnglish: '英语',
  prelimMath: '数学',
  prelimMajor: '专业课',
  status: '状态',
  remarks: '备注'
}

const common = [
  { prop: 'id', label: 'ID', readonly: true, width: 72 },
  { prop: 'enabled', label: '启用', type: 'switch', width: 88 }
]

const schoolRegionOptions = ['北京', '天津', '河北', '山西', '内蒙古', '辽宁', '吉林', '黑龙江', '上海', '江苏', '浙江', '安徽', '福建', '江西', '山东', '河南', '湖北', '湖南', '广东', '广西', '海南', '重庆', '四川', '贵州', '云南', '西藏', '陕西', '甘肃', '青海', '宁夏', '新疆']
const schoolCategoryOptions = ['综合类', '理工类', '师范类', '农林类', '医药类', '财经类', '政法类', '语言类', '艺术类', '体育类', '民族类', '军事类']
const schoolLevelOptions = ['985', '211', '双一流', '省重点', '普通院校', '民办院校']
const schoolTypeTextOptions = ['985', '211', '双一流', '省重点', '普通院校', '民办院校', '综合类', '理工类', '师范类', '农林类', '医药类', '财经类', '政法类', '语言类', '艺术类', '体育类', '民族类', '军事类']
const majorDegreeTypeOptions = ['学术型硕士', '专业型硕士']
const studyTypeOptions = ['全日制', '非全日制']
const subjectEvaluationOptions = ['B-', 'B', 'B+', 'A-', 'A', 'A+']
const doctoralFlagOptions = ['有', '无']

export const resources = {
  schools: {
    title: '院校管理',
    subtitle: '维护用户端院校列表的核心数据',
    columns: ['schoolCode', 'schoolName', 'region', 'schoolTypeText', 'majorCount', 'enrollCount', 'enabled'],
    fields: [
      ...common,
      { prop: 'schoolCode', label: '院校代码', required: true },
      { prop: 'schoolName', label: '院校名称', required: true },
      { prop: 'region', label: '地区', type: 'select', options: schoolRegionOptions },
      { prop: 'schoolCategory', label: '院校类别', type: 'select', options: schoolCategoryOptions },
      { prop: 'levelTags', label: '层次标签', type: 'select', multiple: true, options: schoolLevelOptions },
      { prop: 'schoolTypeText', label: '展示标签', type: 'select', multiple: true, options: schoolTypeTextOptions },
      { prop: 'majorCount', label: '专业数', type: 'number', readonly: true },
      { prop: 'enrollCount', label: '招生人数', type: 'number', readonly: true }
    ]
  },
  'school-profiles': {
    title: '院校资料',
    subtitle: '简介、官网、电话、校徽与封面图',
    columns: ['id', 'schoolId', 'shortName', 'englishName', 'contactPhone', 'officialWebsite', 'enabled'],
    fields: [
      ...common,
      { prop: 'schoolId', label: '院校ID', type: 'number', required: true },
      { prop: 'shortName', label: '简称' },
      { prop: 'englishName', label: '英文名' },
      { prop: 'logoUrl', label: '校徽URL', type: 'url' },
      { prop: 'coverUrl', label: '封面URL', type: 'url' },
      { prop: 'intro', label: '简介', type: 'textarea' },
      { prop: 'contactPhone', label: '联系电话' },
      { prop: 'officialWebsite', label: '官网URL', type: 'url' },
      { prop: 'graduateAdmissionUrl', label: '研招网URL', type: 'url' },
      { prop: 'sourceUrl', label: '来源URL', type: 'url' }
    ]
  },
  'school-rankings': {
    ...simple('排名标签', ['schoolId', 'rankingName', 'rankingValue', 'rankingYear', 'sortOrder'], '维护院校详情页排名标签'),
    columns: ['rankingName', 'rankingValue', 'rankingYear', 'sortOrder', 'enabled']
  },
  'school-media': simple('媒体资源', ['schoolId', 'mediaType', 'mediaUrl', 'coverUrl', 'title', 'sortOrder'], '院校图文/视频展示资源', { mediaUrl: 'url', coverUrl: 'url' }),
  'school-facts': simple('基础指标', ['schoolId', 'factKey', 'factLabel', 'factValue', 'unit', 'sortOrder'], '院校详情页基本信息宫格'),
  'campus-addresses': simple('校区地址', ['schoolId', 'campusName', 'address', 'sortOrder'], '院校校区与地址'),
  'school-subjects': {
    title: '开设学科',
    subtitle: '维护院校开设学科、评估结果和博士点情况',
    columns: ['id', 'subjectName', 'evaluation', 'doctoralFlag', 'enabled'],
    fields: [
      ...common,
      { prop: 'schoolId', label: '院校ID', type: 'number', required: true },
      { prop: 'subjectName', label: '学科名称', required: true },
      { prop: 'evaluation', label: '评估', type: 'select', options: subjectEvaluationOptions },
      { prop: 'doctoralFlag', label: '博士点', type: 'select', options: doctoralFlagOptions }
    ]
  },
  'school-notices': {
    title: '院校公告',
    subtitle: '维护院校详情页公告内容，正文支持 Markdown 原文',
    columns: ['id', 'title', 'summary', 'publishTime', 'sortOrder', 'enabled'],
    fields: [
      ...common,
      { prop: 'schoolId', label: '院校ID', type: 'number', required: true },
      { prop: 'title', label: '标题', required: true },
      { prop: 'summary', label: '摘要' },
      { prop: 'content', label: 'Markdown 内容', type: 'textarea' },
      { prop: 'publishTime', label: '发布时间', type: 'date' },
      { prop: 'sortOrder', label: '排序', type: 'number' }
    ]
  },
  departments: simple('院系管理', ['schoolId', 'deptName'], '专业目录关联的院系数据'),
  'major-dictionaries': {
    title: '专业字典',
    subtitle: '全局唯一专业定义，同一专业只维护一次，学校开设记录自动关联到这里。',
    columns: ['id', 'majorCode', 'majorName', 'degreeType', 'categoryCode', 'schoolCount', 'enabled'],
    fields: [
      ...common,
      { prop: 'majorCode', label: '专业代码', required: true },
      { prop: 'majorName', label: '专业名称', required: true },
      { prop: 'degreeType', label: '学位类别' },
      { prop: 'categoryCode', label: '分类代码' },
      { prop: 'sortOrder', label: '排序', type: 'number' }
    ]
  },
  'major-categories': simple('专业分类', ['code', 'name', 'degreeType', 'parentCode', 'levelNum', 'sortOrder'], '专业门类与一级学科字典'),
  'major-catalogs': {
    title: '专业目录',
    subtitle: '用户端专业详情和院校专业列表的核心来源',
    columns: ['id', 'year', 'schoolId', 'majorCode', 'majorName', 'majorDirection', 'studyType', 'enrollmentNum', 'enabled'],
    fields: [
      ...common,
      { prop: 'year', label: '年份', type: 'number' },
      { prop: 'schoolId', label: '院校ID', type: 'number', required: true },
      { prop: 'deptId', label: '院系ID', type: 'number' },
      { prop: 'majorDictionaryId', label: '专业字典ID', type: 'number', readonly: true },
      { prop: 'majorCode', label: '专业代码', required: true },
      { prop: 'majorName', label: '专业名称', required: true },
      { prop: 'majorDirection', label: '专业类型', type: 'select', options: majorDegreeTypeOptions, required: true },
      { prop: 'studyType', label: '学习方式', type: 'select', options: studyTypeOptions, required: true },
      { prop: 'enrollmentNum', label: '招生人数', type: 'number' }
    ]
  },
  'major-directions': {
    title: '研究方向',
    subtitle: '专业下的研究方向、考试科目、参考书目和备注',
    columns: ['id', 'year', 'directionCode', 'researchDir', 'enrollmentNum', 'examType', 'enabled'],
    fields: [
      ...common,
      { prop: 'schoolId', label: '院校ID', type: 'number', required: true },
      { prop: 'deptId', label: '院系ID', type: 'number' },
      { prop: 'majorCatalogId', label: '专业目录ID', type: 'number', required: true },
      { prop: 'year', label: '年份', type: 'number' },
      { prop: 'directionCode', label: '方向编号', placeholder: '例如 00、01、02' },
      { prop: 'researchDir', label: '研究方向', required: true },
      { prop: 'enrollmentNum', label: '招生人数', type: 'number' },
      { prop: 'examType', label: '考试方式' },
      { prop: 'politics', label: '政治/管综' },
      { prop: 'foreignLang', label: '外语' },
      { prop: 'majorSubject1', label: '专业课一' },
      { prop: 'majorSubject2', label: '专业课二' },
      { prop: 'referenceBooks', label: '参考书目', type: 'textarea' },
      { prop: 'remarks', label: '备注', type: 'textarea' },
      { prop: 'sortOrder', label: '排序', type: 'number' }
    ]
  },
  'enrollment-plans': {
    ...simple('招生计划', ['schoolId', 'deptId', 'majorCatalogId', 'researchDirectionId', 'year', 'planTotal', 'recommendExemptNum', 'unifiedExamNum', 'studyType', 'durationYears', 'tuition', 'remarks'], '按年度维护该院系该专业研究方向的招生计划', { durationYears: 'number', tuition: 'number' }),
    columns: ['planTotal', 'recommendExemptNum', 'unifiedExamNum', 'studyType', 'durationYears', 'tuition', 'remarks', 'enabled']
  },
  'score-lines': {
    ...simple('分数线', ['schoolId', 'deptId', 'majorCatalogId', 'researchDirectionId', 'year', 'totalScore', 'politicsScore', 'foreignLangScore', 'majorSubject1Score', 'majorSubject2Score'], '按年度维护该专业研究方向的总分和各科分数线'),
    columns: ['totalScore', 'politicsScore', 'foreignLangScore', 'majorSubject1Score', 'majorSubject2Score', 'enabled']
  },
  'first-choice-stats': {
    ...simple('一志愿统计', ['majorCatalogId', 'researchDirectionId', 'applyCount', 'firstChoiceNum', 'adjustmentNum', 'maxScore', 'minScore', 'avgScore', 'remarks'], '录取最低分、平均分等考情统计'),
    columns: ['applyCount', 'firstChoiceNum', 'adjustmentNum', 'maxScore', 'minScore', 'avgScore', 'remarks', 'enabled']
  },
  'adjustment-stats': {
    ...simple('调剂统计', ['majorCatalogId', 'researchDirectionId', 'adjAdmissionNum', 'adjMaxScore', 'adjMinScore', 'adjAvgScore', 'remarks'], '调剂录取统计'),
    columns: ['adjAdmissionNum', 'adjMaxScore', 'adjMinScore', 'adjAvgScore', 'remarks', 'enabled']
  },
  'retest-stats': {
    ...simple('复试统计', ['majorCatalogId', 'researchDirectionId', 'retestPeopleCount', 'maxScore', 'minScore', 'remarks'], '复试人数与分数分布'),
    columns: ['retestPeopleCount', 'maxScore', 'minScore', 'remarks', 'enabled']
  },
  'retest-list': {
    ...simple('复试名单', ['schoolId', 'majorCatalogId', 'researchDirectionId', 'candidateNo', 'candidateName', 'politicsMgt', 'foreignLang', 'majorSubject1', 'majorSubject2', 'preliminaryScore', 'specialPlan', 'remarks'], '仅维护脱敏样本'),
    columns: ['candidateNo', 'candidateName', 'politicsMgt', 'foreignLang', 'majorSubject1', 'majorSubject2', 'preliminaryScore', 'specialPlan', 'remarks', 'enabled']
  },
  'admission-list': {
    ...simple('拟录取名单', ['schoolId', 'majorCatalogId', 'researchDirectionId', 'candidateNo', 'candidateName', 'preliminaryScore', 'candidateType', 'specialPlan', 'remarks'], '仅维护脱敏样本'),
    columns: ['candidateNo', 'candidateName', 'preliminaryScore', 'candidateType', 'specialPlan', 'remarks', 'enabled']
  },
  'adjustment-notices': {
    title: '调剂信息',
    subtitle: '维护用户端调剂页展示的公告、名额、参考分数线与学习方式',
    columns: ['id', 'title', 'schoolId', 'majorCatalogId', 'quota', 'minScore', 'studyType', 'published', 'enabled'],
    fields: [
      ...common,
      { prop: 'schoolId', label: '院校ID', type: 'number', required: true },
      { prop: 'majorCatalogId', label: '专业目录ID', type: 'number' },
      { prop: 'researchDirectionId', label: '研究方向ID', type: 'number' },
      { prop: 'title', label: '标题', required: true },
      { prop: 'quota', label: '名额', type: 'number' },
      { prop: 'minScore', label: '参考分数线', type: 'number' },
      { prop: 'studyType', label: '学习方式', type: 'select', options: studyTypeOptions },
      { prop: 'published', label: '发布', type: 'switch' },
      { prop: 'sortOrder', label: '排序', type: 'number' },
      { prop: 'content', label: '内容', type: 'textarea' }
    ]
  },
  'home-banners': {
    title: '首页 Banner',
    subtitle: '维护首页顶部轮播图，仅用于展示，不配置点击跳转',
    columns: ['title', 'subtitle', 'imageUrl', 'sortOrder', 'enabled'],
    fields: [
      ...common,
      { prop: 'title', label: '标题' },
      { prop: 'subtitle', label: '副标题' },
      { prop: 'imageUrl', label: '轮播图', type: 'image' },
      { prop: 'sortOrder', label: '排序', type: 'number' }
    ]
  },
  'home-action-cards': simple('首页卡片', ['title', 'subtitle', 'themeColor', 'linkTarget', 'sortOrder'], '首页四宫格入口'),
  'home-ranking-items': simple('首页热榜', ['rankingType', 'title', 'subtitle', 'metricLabel', 'metricValue', 'targetId', 'sortOrder'], '院校热榜和专业热榜'),
  notices: simple('公告维护', ['title', 'summary', 'content', 'sortOrder'], '首页公告和后续通知'),
  'app-users': simple('用户账号', ['openid', 'nickname', 'avatarUrl', 'prelimPolitics', 'prelimEnglish', 'prelimMath', 'prelimMajor', 'status'], '用户端账号与预估成绩', { avatarUrl: 'url' }),
  'admin-users': {
    title: '管理员',
    subtitle: '后台登录账号，第一版保留角色字段',
    columns: ['id', 'username', 'realName', 'role', 'status', 'enabled'],
    fields: [
      ...common,
      { prop: 'username', label: '账号', required: true },
      { prop: 'password', label: '新密码', type: 'password', placeholder: '编辑时留空则不修改' },
      { prop: 'realName', label: '姓名' },
      { prop: 'role', label: '角色' },
      { prop: 'status', label: '状态' }
    ]
  }
}

export function getResourceConfig(key) {
  return resources[key] || resources.schools
}

function simple(title, props, subtitle, typeOverrides = {}) {
  const fields = [...common]
  props.forEach((prop) => {
    if (prop === 'enabled' || prop === 'id') return
    fields.push({
      prop,
      label: labels[prop] || prop,
      type: inferType(prop, typeOverrides[prop])
    })
  })
  return {
    title,
    subtitle,
    columns: ['id', ...props.slice(0, 6), 'enabled'],
    fields
  }
}

function inferType(prop, override) {
  if (override) return override
  if (prop.toLowerCase().includes('content') || prop.toLowerCase().includes('remarks') || prop.toLowerCase().includes('intro')) return 'textarea'
  if (prop.toLowerCase().includes('url')) return 'url'
  if (prop.toLowerCase().includes('count') || prop.toLowerCase().includes('num') || prop.toLowerCase().includes('score') || prop.endsWith('Id') || prop === 'year' || prop === 'sortOrder' || prop === 'published') return 'number'
  return 'text'
}
