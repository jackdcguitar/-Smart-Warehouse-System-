<template>
  <div class="container">
    <nav class="nav">
      <ul class="nav-list">
        <li class="nav-item active">入庫作業</li>
        <li class="nav-item" @click="$router.push('/outbound')">出庫作業</li>
        <li class="nav-item" @click="$router.push('/stocktaking')">盤點作業</li>
        <li class="nav-item" @click="$router.push('/inventory')">庫存查詢</li>
      </ul>
    </nav>

    <div class="card">
      <div class="card-header">掃描 QR Code 入庫</div>

      <div v-if="successMessage" class="alert alert-success">
        {{ successMessage }}
      </div>

      <div v-if="errorMessage" class="alert alert-error">
        {{ errorMessage }}
      </div>

      <div class="qr-scanner">
        <qrcode-stream @decode="onDecode" @init="onInit"></qrcode-stream>
      </div>

      <form @submit.prevent="handleSubmit" class="mt-3">
        <div class="form-group">
          <label class="form-label">商品編號</label>
          <input v-model="form.productCode" type="text" class="form-input" required />
        </div>

        <div class="form-group">
          <label class="form-label">庫位編號</label>
          <input v-model="form.locationCode" type="text" class="form-input" required />
        </div>

        <div class="form-group">
          <label class="form-label">數量</label>
          <input v-model="form.quantity" type="number" class="form-input" required />
        </div>

        <div class="form-group">
          <label class="form-label">批次號</label>
          <input v-model="form.batchNumber" type="text" class="form-input" required />
        </div>

        <button type="submit" class="btn btn-primary">提交入庫</button>
      </form>
    </div>
  </div>
</template>

<script>
import { ref } from 'vue'
import { QrcodeStream } from 'vue-qrcode-reader'
import axios from '@/api/axios'

export default {
  name: 'InboundScan',
  components: {
    QrcodeStream
  },
  setup() {
    const form = ref({
      productCode: '',
      locationCode: '',
      quantity: 0,
      batchNumber: ''
    })

    const successMessage = ref('')
    const errorMessage = ref('')

    const onDecode = (decodedString) => {
      const parts = decodedString.split('|')
      if (parts.length >= 4) {
        form.value.productCode = parts[1]
        form.value.quantity = parts[2]
        form.value.batchNumber = parts[3]
      }
    }

    const onInit = async (promise) => {
      try {
        await promise
      } catch (error) {
        console.error('QR Scanner error:', error)
      }
    }

    const handleSubmit = async () => {
      try {
        successMessage.value = ''
        errorMessage.value = ''

        await axios.post('/inbound/scan', form.value)
        successMessage.value = '入庫成功！'

        // Reset form
        form.value = {
          productCode: '',
          locationCode: '',
          quantity: 0,
          batchNumber: ''
        }
      } catch (error) {
        errorMessage.value = '入庫失敗: ' + (error.response?.data?.message || error.message)
      }
    }

    return {
      form,
      successMessage,
      errorMessage,
      onDecode,
      onInit,
      handleSubmit
    }
  }
}
</script>
