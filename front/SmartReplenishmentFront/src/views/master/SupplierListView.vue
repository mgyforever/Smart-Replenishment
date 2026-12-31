<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import MasterNav from './components/MasterNav.vue'
import { useMasterAccess } from './useMasterAccess'
import { createSupplier, getSuppliers, updateSupplier } from '@/api/master'
import { STATUS_LABEL, type SupplierResponse, type SupplierSaveRequest } from '@/types/master'
import './master.css'

const { canMaintain } = useMasterAccess()

const loading = ref(false)
const suppliers = ref<SupplierResponse[]>([])
const keyword = ref('')
const statusFilter = ref('')

const filtered = computed(() => {
  const key = keyword.value.trim().toLowerCase()
  return suppliers.value.filter((s) => {
    const matchStatus = !statusFilter.value || s.status === statusFilter.value
    const matchKey =
      !key ||
      s.supplierCode.toLowerCase().includes(key) ||
      s.supplierName.toLowerCase().includes(key) ||
      (s.contactName ?? '').toLowerCase().includes(key)
    return matchStatus && matchKey
  })
})

function labelOf(code: string): string {
  return STATUS_LABEL[code as keyof typeof STATUS_LABEL] ?? code
}

async function loadSuppliers() {
  loading.value = true
  try {
    suppliers.value = await getSuppliers()
  } finally {
    loading.value = false
  }
}

const dialog = ref(false)
const editingId = ref<number | null>(null)
const saving = ref(false)
const form = reactive<SupplierSaveRequest>({
  supplierCode: '',
  supplierName: '',
  contactName: null,
  contactPhone: null,
  leadTimeDays: 1,
  status: 'ENABLED',
})

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    supplierCode: '',
    supplierName: '',
    contactName: null,
    contactPhone: null,
    leadTimeDays: 1,
    status: 'ENABLED',
  })
  dialog.value = true
}

function openEdit(row: SupplierResponse) {
  editingId.value = row.supplierId
  Object.assign(form, {
    supplierCode: row.supplierCode,
    supplierName: row.supplierName,
    contactName: row.contactName,
    contactPhone: row.contactPhone,
    leadTimeDays: row.leadTimeDays,
    status: row.status,
  })
  dialog.value = true
}

async function submit() {
  if (!form.supplierCode.trim() || !form.supplierName.trim()) {
    ElMessage.warning('供应商编码与名称不能为空')
    return
  }
  if (form.leadTimeDays === null || form.leadTimeDays === undefined || form.leadTimeDays < 0) {
    ElMessage.warning('提前期必须为非负整数')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateSupplier(editingId.value, { ...form })
      ElMessage.success('供应商已更新')
    } else {
      await createSupplier({ ...form })
      ElMessage.success('供应商已创建')
    }
    dialog.value = false
    await loadSuppliers()
  } finally {
    saving.value = false
  }
}

onMounted(loadSuppliers)
</script>

<template>
  <div class="master-page">
    <PageHeader title="供应商" subtitle="维护供应商档案；SKU 通过 supplier_id 关联主供应商。">
      <template #actions>
        <el-button @click="loadSuppliers">刷新</el-button>
        <el-button v-if="canMaintain" type="primary" @click="openCreate">新增供应商</el-button>
      </template>
    </PageHeader>
    <MasterNav />

    <div class="master-card">
      <div class="master-toolbar">
        <el-input v-model="keyword" placeholder="搜索编码 / 名称 / 联系人" clearable style="width: 250px" />
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 120px">
          <el-option label="启用" value="ENABLED" />
          <el-option label="停用" value="DISABLED" />
        </el-select>
        <span class="master-muted">共 {{ filtered.length }} 家供应商</span>
      </div>
    </div>

    <div class="master-card">
      <el-table v-loading="loading" :data="filtered" stripe style="width: 100%">
        <el-table-column prop="supplierCode" label="供应商编码" width="150" />
        <el-table-column prop="supplierName" label="供应商名称" min-width="190" />
        <el-table-column prop="contactName" label="联系人" width="110">
          <template #default="{ row }">{{ row.contactName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="contactPhone" label="联系电话" width="140">
          <template #default="{ row }">{{ row.contactPhone || '—' }}</template>
        </el-table-column>
        <el-table-column prop="leadTimeDays" label="提前期(天)" width="110" align="right" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <StatusTag
              :text="labelOf(row.status)"
              :tone="row.status === 'ENABLED' ? 'success' : 'neutral'"
            />
          </template>
        </el-table-column>
        <el-table-column v-if="canMaintain" label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="master-empty">暂无供应商数据</div>
        </template>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="editingId ? '编辑供应商' : '新增供应商'" width="620px" destroy-on-close>
      <el-form label-position="top">
        <div class="master-form-grid">
          <el-form-item label="供应商编码">
            <el-input v-model="form.supplierCode" placeholder="如 SUP-001" />
          </el-form-item>
          <el-form-item label="供应商名称">
            <el-input v-model="form.supplierName" />
          </el-form-item>
          <el-form-item label="联系人">
            <el-input v-model="form.contactName" placeholder="可空" />
          </el-form-item>
          <el-form-item label="联系电话">
            <el-input v-model="form.contactPhone" placeholder="可空" />
          </el-form-item>
          <el-form-item label="提前期（天）">
            <el-input-number v-model="form.leadTimeDays" :min="0" :max="365" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option label="启用" value="ENABLED" />
              <el-option label="停用" value="DISABLED" />
            </el-select>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
