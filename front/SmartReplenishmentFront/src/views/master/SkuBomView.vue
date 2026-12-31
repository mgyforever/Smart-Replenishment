<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import MasterNav from './components/MasterNav.vue'
import { useMasterAccess } from './useMasterAccess'
import {
  createDish,
  createSku,
  disableSku,
  getBom,
  getDishes,
  getSkus,
  getSuppliers,
  saveBom,
  saveUnitConversions,
  updateDish,
  updateSku,
} from '@/api/master'
import {
  STATUS_LABEL,
  type BomLineRequest,
  type DishDto,
  type DishSaveRequest,
  type SkuDto,
  type SkuSaveRequest,
  type SupplierResponse,
  type UnitConversionRequest,
} from '@/types/master'
import './master.css'

const { canMaintain } = useMasterAccess()

const loading = ref(false)
const savingSku = ref(false)
const savingConversion = ref(false)
const savingBom = ref(false)
const skus = ref<SkuDto[]>([])
const dishes = ref<DishDto[]>([])
const suppliers = ref<SupplierResponse[]>([])
const skuKeyword = ref('')

const selectedSkuId = ref<number | null>(null)
const isNewSku = ref(false)
const skuForm = reactive<SkuSaveRequest>({
  skuCode: '',
  skuName: '',
  categoryCode: 'VEG',
  baseUnit: 'KG',
  shelfLifeDays: 3,
  supplierId: 0,
  stdCost: 0,
  status: 'ENABLED',
})
const conversions = ref<UnitConversionRequest[]>([])
const selectedDishId = ref<number | null>(null)
const bomItems = ref<BomLineRequest[]>([])
const bomLoading = ref(false)

const filteredSkus = computed(() => {
  const key = skuKeyword.value.trim().toLowerCase()
  if (!key) return skus.value
  return skus.value.filter((s) => s.skuCode.toLowerCase().includes(key) || s.skuName.toLowerCase().includes(key))
})

const enabledSkus = computed(() => skus.value.filter((s) => s.status === 'ENABLED'))
const selectedDish = computed(() => dishes.value.find((d) => d.dishId === selectedDishId.value) ?? null)
const baseRow = computed(() => conversions.value[0] ?? null)
const extraConversions = computed(() => conversions.value.slice(1))

function labelOf(code: string): string {
  return STATUS_LABEL[code as keyof typeof STATUS_LABEL] ?? code
}

function unitOptions(skuId: number): string[] {
  const sku = skus.value.find((s) => s.skuId === skuId)
  if (!sku) return []
  const units = new Set<string>([sku.baseUnit])
  sku.unitConversions?.forEach((c) => units.add(c.fromUnit))
  return [...units]
}

function ensureConversions(sku: SkuDto): UnitConversionRequest[] {
  const base = (sku.unitConversions ?? []).find((c) => c.isBase) ?? {
    fromUnit: sku.baseUnit,
    toUnit: sku.baseUnit,
    factor: 1,
    isBase: true,
  }
  const extras = (sku.unitConversions ?? [])
    .filter((c) => !c.isBase)
    .map((c) => ({ fromUnit: c.fromUnit, toUnit: sku.baseUnit, factor: c.factor, isBase: false }))
  return [{ fromUnit: base.fromUnit, toUnit: sku.baseUnit, factor: base.factor, isBase: true }, ...extras]
}

async function loadSkus() {
  skus.value = await getSkus({})
}

async function loadDishes() {
  dishes.value = await getDishes()
}

async function loadSuppliers() {
  suppliers.value = await getSuppliers()
}

function selectSku(row: SkuDto) {
  selectedSkuId.value = row.skuId
  isNewSku.value = false
  Object.assign(skuForm, {
    skuCode: row.skuCode,
    skuName: row.skuName,
    categoryCode: row.categoryCode,
    baseUnit: row.baseUnit,
    shelfLifeDays: row.shelfLifeDays,
    supplierId: row.supplierId,
    stdCost: row.stdCost,
    status: row.status,
  })
  conversions.value = ensureConversions(row)
}

function newSku() {
  selectedSkuId.value = null
  isNewSku.value = true
  const firstSupplier = suppliers.value.find((s) => s.status === 'ENABLED') ?? suppliers.value[0]
  Object.assign(skuForm, {
    skuCode: '',
    skuName: '',
    categoryCode: 'VEG',
    baseUnit: 'KG',
    shelfLifeDays: 3,
    supplierId: firstSupplier?.supplierId ?? 0,
    stdCost: 0,
    status: 'ENABLED',
  })
  conversions.value = []
}

async function saveSku() {
  if (!skuForm.skuCode.trim() || !skuForm.skuName.trim() || !skuForm.categoryCode.trim() || !skuForm.baseUnit.trim()) {
    ElMessage.warning('SKU 编码、名称、分类和基本单位不能为空')
    return
  }
  if (!skuForm.supplierId) {
    ElMessage.warning('请选择主供应商')
    return
  }
  if (skuForm.shelfLifeDays === null || skuForm.shelfLifeDays === undefined || skuForm.shelfLifeDays <= 0) {
    ElMessage.warning('保质期必须大于 0 天')
    return
  }
  savingSku.value = true
  try {
    if (isNewSku.value) {
      const created = await createSku({ ...skuForm })
      await loadSkus()
      const row = skus.value.find((s) => s.skuId === created.skuId)
      if (row) selectSku(row)
      ElMessage.success('SKU 已创建，已自动添加基本单位行')
    } else if (selectedSkuId.value) {
      await updateSku(selectedSkuId.value, { ...skuForm })
      await loadSkus()
      const row = skus.value.find((s) => s.skuId === selectedSkuId.value)
      if (row) selectSku(row)
      ElMessage.success('SKU 已保存')
    }
  } finally {
    savingSku.value = false
  }
}

async function turnOffSku() {
  if (!selectedSkuId.value) return
  const row = skus.value.find((s) => s.skuId === selectedSkuId.value)
  const confirmed = await ElMessageBox.confirm(
    `停用 SKU「${row?.skuName ?? ''}」后，F2–F6 与导入将不再接受该 SKU；历史快照仍保留。`,
    '停用 SKU',
    { type: 'warning', confirmButtonText: '确认停用', cancelButtonText: '取消' },
  )
    .then(() => true)
    .catch(() => false)
  if (!confirmed) return
  await disableSku(selectedSkuId.value)
  ElMessage.success('SKU 已停用')
  await loadSkus()
  const updated = skus.value.find((s) => s.skuId === selectedSkuId.value)
  if (updated) selectSku(updated)
}

function addConversion() {
  if (!selectedSkuId.value || isNewSku.value) return
  conversions.value.push({ fromUnit: '', toUnit: skuForm.baseUnit, factor: 1, isBase: false })
}

function removeConversion(index: number) {
  if (index === 0) return
  conversions.value.splice(index, 1)
}

async function saveConversions() {
  if (!selectedSkuId.value) return
  if (!baseRow.value) {
    ElMessage.warning('缺少基本单位行')
    return
  }
  const names = new Set<string>()
  for (const item of conversions.value) {
    if (!item.fromUnit.trim()) {
      ElMessage.warning('来源单位不能为空')
      return
    }
    if (names.has(item.fromUnit)) {
      ElMessage.warning(`来源单位重复：${item.fromUnit}`)
      return
    }
    names.add(item.fromUnit)
    if (item.factor === null || item.factor === undefined || item.factor <= 0) {
      ElMessage.warning('换算系数必须大于 0')
      return
    }
  }
  savingConversion.value = true
  try {
    await saveUnitConversions(selectedSkuId.value, conversions.value.map((c) => ({ ...c, toUnit: skuForm.baseUnit })))
    ElMessage.success('单位换算已保存')
    await loadSkus()
    const row = skus.value.find((s) => s.skuId === selectedSkuId.value)
    if (row) selectSku(row)
  } finally {
    savingConversion.value = false
  }
}

// ---------- 菜品与 BOM ----------
async function loadBom() {
  if (!selectedDishId.value) {
    bomItems.value = []
    return
  }
  bomLoading.value = true
  try {
    const bom = await getBom(selectedDishId.value)
    bomItems.value = (bom.items ?? []).map((i) => ({
      skuId: i.skuId,
      qtyPerDish: i.qtyPerDish,
      unit: i.unit,
      lossRate: i.lossRate,
      isOptional: i.isOptional,
    }))
  } finally {
    bomLoading.value = false
  }
}

function onBomSkuChange(index: number) {
  const line = bomItems.value[index]
  if (!line) return
  const options = unitOptions(line.skuId)
  if (!line.unit || !options.includes(line.unit)) {
    line.unit = options[0] ?? ''
  }
}

function addBomLine() {
  const used = new Set(bomItems.value.map((i) => i.skuId))
  const candidate = enabledSkus.value.find((s) => !used.has(s.skuId))
  if (!candidate) {
    ElMessage.warning('没有可添加的启用 SKU（同一菜品不可重复）')
    return
  }
  bomItems.value.push({
    skuId: candidate.skuId,
    qtyPerDish: 1,
    unit: candidate.baseUnit,
    lossRate: 0,
    isOptional: false,
  })
}

function removeBomLine(index: number) {
  bomItems.value.splice(index, 1)
}

async function submitBom() {
  if (!selectedDishId.value) return
  const ids = new Set<number>()
  for (const item of bomItems.value) {
    if (!item.skuId) {
      ElMessage.warning('请选择原料 SKU')
      return
    }
    if (ids.has(item.skuId)) {
      ElMessage.warning('同一菜品不能重复使用 SKU')
      return
    }
    ids.add(item.skuId)
    if (item.qtyPerDish === null || item.qtyPerDish === undefined || item.qtyPerDish <= 0) {
      ElMessage.warning('每份用量必须大于 0')
      return
    }
    if (item.lossRate === null || item.lossRate === undefined || item.lossRate < 0 || item.lossRate > 1) {
      ElMessage.warning('损耗率必须在 0 到 1 之间')
      return
    }
    if (!item.unit) {
      ElMessage.warning('请选择单位')
      return
    }
  }
  savingBom.value = true
  try {
    await saveBom(selectedDishId.value, bomItems.value.map((i) => ({ ...i })))
    ElMessage.success('BOM 已保存')
    await loadBom()
  } finally {
    savingBom.value = false
  }
}

const dishDialog = ref(false)
const dishSaving = ref(false)
const editingDishId = ref<number | null>(null)
const dishForm = reactive<DishSaveRequest>({
  dishCode: '',
  dishName: '',
  dishCategory: '',
  salePrice: 0,
  status: 'ENABLED',
  effectiveDate: new Date().toISOString().slice(0, 10),
})

function openCreateDish() {
  editingDishId.value = null
  Object.assign(dishForm, {
    dishCode: '',
    dishName: '',
    dishCategory: '',
    salePrice: 0,
    status: 'ENABLED',
    effectiveDate: new Date().toISOString().slice(0, 10),
  })
  dishDialog.value = true
}

function openEditDish() {
  const dish = selectedDish.value
  if (!dish) return
  editingDishId.value = dish.dishId
  Object.assign(dishForm, {
    dishCode: dish.dishCode,
    dishName: dish.dishName,
    dishCategory: dish.dishCategory,
    salePrice: dish.salePrice,
    status: dish.status,
    effectiveDate: dish.effectiveDate,
  })
  dishDialog.value = true
}

async function submitDish() {
  if (!dishForm.dishCode.trim() || !dishForm.dishName.trim() || !dishForm.dishCategory.trim()) {
    ElMessage.warning('菜品编码、名称、分类不能为空')
    return
  }
  dishSaving.value = true
  try {
    if (editingDishId.value) {
      await updateDish(editingDishId.value, { ...dishForm })
      ElMessage.success('菜品已保存')
    } else {
      const created = await createDish({ ...dishForm })
      ElMessage.success('菜品已创建')
      await loadDishes()
      selectedDishId.value = created.dishId
      dishDialog.value = false
      await loadBom()
      return
    }
    dishDialog.value = false
    await loadDishes()
    await loadBom()
  } finally {
    dishSaving.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    await Promise.all([loadSkus(), loadDishes(), loadSuppliers()])
    if (skus.value.length) {
      selectSku(skus.value[0]!)
    } else {
      newSku()
    }
    if (dishes.value.length) {
      selectedDishId.value = dishes.value[0]!.dishId
      await loadBom()
    }
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="master-page">
    <PageHeader title="SKU 与 BOM" subtitle="维护 SKU、单位换算、供应商关联以及菜品配方；BOM 只允许引用启用 SKU。">
      <template #actions>
        <el-button v-if="canMaintain" @click="newSku">新增 SKU</el-button>
        <el-button v-if="canMaintain" @click="openCreateDish">新增菜品</el-button>
      </template>
    </PageHeader>
    <MasterNav />

    <div v-loading="loading" class="master-split">
      <div class="master-card">
        <div class="master-section-title">
          商品列表
          <span class="master-muted">{{ skus.length }} 个 SKU</span>
        </div>
        <el-input v-model="skuKeyword" placeholder="搜索 SKU 编码 / 名称" clearable style="margin-bottom: 8px" />
        <div class="master-list">
          <div
            v-for="s in filteredSkus"
            :key="s.skuId"
            class="master-list-item"
            :class="{ active: !isNewSku && selectedSkuId === s.skuId }"
            @click="selectSku(s)"
          >
            <div class="name">
              {{ s.skuName }}
              <StatusTag
                :text="labelOf(s.status)"
                :tone="s.status === 'ENABLED' ? 'success' : 'neutral'"
                style="float: right"
              />
            </div>
            <div class="meta">{{ s.skuCode }} · {{ s.categoryCode }} · {{ s.baseUnit }} · 保质期 {{ s.shelfLifeDays }} 天</div>
          </div>
          <div v-if="!filteredSkus.length" class="master-empty">没有匹配的 SKU</div>
        </div>
      </div>

      <div class="master-page" style="gap: 12px">
        <div class="master-card">
          <div class="master-section-title">
            {{ isNewSku ? '新增 SKU' : 'SKU 基础信息' }}
            <span class="master-muted" style="margin-left: auto; font-weight: 400">
              标准成本供 F3 估算订货金额、F4/F6 成本口径使用
            </span>
          </div>
          <el-form label-position="top">
            <div class="master-form-grid">
              <el-form-item label="SKU 编码">
                <el-input v-model="skuForm.skuCode" placeholder="如 SKU101" />
              </el-form-item>
              <el-form-item label="SKU 名称">
                <el-input v-model="skuForm.skuName" />
              </el-form-item>
              <el-form-item label="分类">
                <el-input v-model="skuForm.categoryCode" placeholder="如 VEG / MEAT / OIL" />
              </el-form-item>
              <el-form-item label="基本单位">
                <el-input v-model="skuForm.baseUnit" :disabled="!isNewSku" placeholder="KG / L / 个" />
              </el-form-item>
              <el-form-item label="保质期（天）">
                <el-input-number v-model="skuForm.shelfLifeDays" :min="1" :max="3650" style="width: 100%" />
              </el-form-item>
              <el-form-item label="主供应商">
                <el-select v-model="skuForm.supplierId" style="width: 100%">
                  <el-option
                    v-for="s in suppliers"
                    :key="s.supplierId"
                    :label="s.supplierName"
                    :value="s.supplierId"
                    :disabled="s.status !== 'ENABLED'"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="标准成本（元/基本单位）">
                <el-input-number v-model="skuForm.stdCost" :min="0" :precision="2" :step="0.1" style="width: 100%" />
              </el-form-item>
              <el-form-item label="状态">
                <el-select v-model="skuForm.status" style="width: 100%">
                  <el-option label="启用" value="ENABLED" />
                  <el-option label="停用" value="DISABLED" />
                </el-select>
              </el-form-item>
            </div>
          </el-form>
          <div v-if="canMaintain" class="master-actions" style="justify-content: flex-end">
            <el-button v-if="!isNewSku && selectedSkuId" @click="turnOffSku">停用 SKU</el-button>
            <el-button type="primary" :loading="savingSku" @click="saveSku">保存 SKU</el-button>
          </div>
          <div v-if="isNewSku" class="master-muted" style="margin-top: 8px">
            保存后由后端自动创建基本单位行；之后再维护箱/袋等换算。
          </div>
        </div>

        <div class="master-card">
          <div class="master-section-title">
            单位换算
            <span class="master-muted">来源单位 → 目标单位 {{ skuForm.baseUnit }}；基本单位行不可删除</span>
          </div>
          <div v-if="isNewSku" class="master-empty">保存 SKU 后可维护单位换算</div>
          <template v-else>
            <el-table :data="conversions" size="small" style="width: 100%">
              <el-table-column label="来源单位" min-width="110">
                <template #default="{ row, $index }">
                  <el-input v-model="row.fromUnit" size="small" :disabled="$index === 0" />
                </template>
              </el-table-column>
              <el-table-column label="目标单位" width="100">
                <template #default>{{ skuForm.baseUnit }}</template>
              </el-table-column>
              <el-table-column label="换算系数" width="130">
                <template #default="{ row, $index }">
                  <el-input-number
                    v-model="row.factor"
                    size="small"
                    :min="0.0001"
                    :precision="4"
                    :disabled="$index === 0"
                    controls-position="right"
                    style="width: 110px"
                  />
                </template>
              </el-table-column>
              <el-table-column label="基本单位" width="100">
                <template #default="{ $index }">
                  <StatusTag v-if="$index === 0" text="唯一基本单位" tone="success" />
                  <span v-else class="master-muted">否</span>
                </template>
              </el-table-column>
              <el-table-column v-if="canMaintain" label="操作" width="80">
                <template #default="{ $index }">
                  <el-button v-if="$index > 0" link type="danger" @click="removeConversion($index)">删除</el-button>
                  <span v-else class="master-muted">不可删</span>
                </template>
              </el-table-column>
            </el-table>
            <div v-if="canMaintain" class="master-actions" style="justify-content: space-between; margin-top: 8px">
              <el-button @click="addConversion">添加换算</el-button>
              <el-button type="primary" :loading="savingConversion" @click="saveConversions">保存换算</el-button>
            </div>
            <div class="master-muted" style="margin-top: 6px">
              示例：1 箱 = 10 KG，则来源单位填「箱」、系数填 10；同一 SKU 的来源单位不可重复。
            </div>
          </template>
        </div>

        <div class="master-card">
          <div class="master-section-title">
            BOM 配方
            <span class="master-muted" style="margin-left: auto; font-weight: 400">按菜品维度维护</span>
            <el-select v-model="selectedDishId" size="small" style="width: 190px" @change="loadBom">
              <el-option
                v-for="d in dishes"
                :key="d.dishId"
                :label="`${d.dishName}（${d.dishCode}）`"
                :value="d.dishId"
              />
            </el-select>
            <el-button v-if="canMaintain" link type="primary" @click="openEditDish">编辑菜品</el-button>
          </div>
          <div v-if="!selectedDishId" class="master-empty">请选择或新增菜品</div>
          <template v-else>
            <div class="master-muted" style="margin-bottom: 8px">
              {{ selectedDish?.dishName }} · {{ selectedDish?.dishCategory }} · 售价 ¥{{ selectedDish?.salePrice }} ·
              {{ labelOf(selectedDish?.status ?? '') }}；
              <span v-if="selectedDish?.status !== 'ENABLED'">菜品已停用，不能保存 BOM</span>
            </div>
            <el-table v-loading="bomLoading" :data="bomItems" size="small" style="width: 100%">
              <el-table-column label="原料 SKU" min-width="190">
                <template #default="{ row, $index }">
                  <el-select v-model="row.skuId" size="small" filterable @change="onBomSkuChange($index)">
                    <el-option
                      v-for="s in skus"
                      :key="s.skuId"
                      :label="`${s.skuCode} ${s.skuName}`"
                      :value="s.skuId"
                      :disabled="s.status !== 'ENABLED'"
                    />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column label="用量/份" width="120">
                <template #default="{ row }">
                  <el-input-number
                    v-model="row.qtyPerDish"
                    size="small"
                    :min="0.0001"
                    :precision="3"
                    :step="0.1"
                    controls-position="right"
                    style="width: 100px"
                  />
                </template>
              </el-table-column>
              <el-table-column label="单位" width="110">
                <template #default="{ row }">
                  <el-select v-model="row.unit" size="small">
                    <el-option v-for="u in unitOptions(row.skuId)" :key="u" :label="u" :value="u" />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column label="损耗率" width="120">
                <template #default="{ row }">
                  <el-input-number
                    v-model="row.lossRate"
                    size="small"
                    :min="0"
                    :max="1"
                    :precision="3"
                    :step="0.01"
                    controls-position="right"
                    style="width: 100px"
                  />
                </template>
              </el-table-column>
              <el-table-column label="可选" width="65">
                <template #default="{ row }">
                  <el-checkbox v-model="row.isOptional" />
                </template>
              </el-table-column>
              <el-table-column v-if="canMaintain" label="操作" width="70">
                <template #default="{ $index }">
                  <el-button link type="danger" @click="removeBomLine($index)">删除</el-button>
                </template>
              </el-table-column>
              <template #empty>
                <div class="master-empty">暂无 BOM 行；清空后保存即删除该菜品全部配方</div>
              </template>
            </el-table>
            <div v-if="canMaintain" class="master-actions" style="justify-content: space-between; margin-top: 8px">
              <el-button @click="addBomLine">添加配方行</el-button>
              <el-button
                type="primary"
                :loading="savingBom"
                :disabled="selectedDish?.status !== 'ENABLED'"
                @click="submitBom"
              >
                保存 BOM
              </el-button>
            </div>
            <div class="master-muted" style="margin-top: 6px">
              每行只能选择一个启用 SKU；同一菜品不可重复；损耗率取值 0–1。
            </div>
          </template>
        </div>
      </div>
    </div>

    <el-dialog v-model="dishDialog" :title="editingDishId ? '编辑菜品' : '新增菜品'" width="600px" destroy-on-close>
      <el-form label-position="top">
        <div class="master-form-grid">
          <el-form-item label="菜品编码">
            <el-input v-model="dishForm.dishCode" placeholder="如 DISH-001" />
          </el-form-item>
          <el-form-item label="菜品名称">
            <el-input v-model="dishForm.dishName" />
          </el-form-item>
          <el-form-item label="菜品分类">
            <el-input v-model="dishForm.dishCategory" placeholder="如 热菜 / 主食" />
          </el-form-item>
          <el-form-item label="售价（元）">
            <el-input-number v-model="dishForm.salePrice" :min="0" :precision="2" :step="0.5" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="dishForm.status" style="width: 100%">
              <el-option label="启用" value="ENABLED" />
              <el-option label="停用" value="DISABLED" />
            </el-select>
          </el-form-item>
          <el-form-item label="生效日期">
            <el-date-picker v-model="dishForm.effectiveDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dishDialog = false">取消</el-button>
        <el-button type="primary" :loading="dishSaving" @click="submitDish">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
