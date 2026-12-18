<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { http } from '../api/http'
import { resolveAssetUrl } from '../config/runtime'
import { useAuth, refreshCurrentUser } from '../composables/auth'
import { useToast } from '../composables/toast'
import RichTextEditor from '../components/RichTextEditor.vue'

const router = useRouter()
const { success, error: toastError } = useToast()

const categories = ref([])
const form = ref({
  categoryId: '',
  title: '',
  content: '',
  imageUrls: [],
  videoUrl: ''
})
const loading = ref(false)
const uploadingMedia = ref(false)

const fileInputRef = ref(null)

function triggerFileInput(type) {
  if (fileInputRef.value) {
    if (type === 'image') {
      fileInputRef.value.accept = 'image/jpeg, image/png, image/gif, image/webp'
    } else if (type === 'video') {
      fileInputRef.value.accept = 'video/mp4, video/webm, video/quicktime'
    }
    fileInputRef.value.click()
  }
}

async function handleFileUpload(event) {
  const files = event.target.files
  if (!files || files.length === 0) return

  uploadingMedia.value = true
  try {
    for (const file of files) {
      const isVideo = file.type.startsWith('video/') || file.name.match(/\.(mp4|webm|mov)$/i)
      
      if (isVideo && form.value.videoUrl) {
        toastError('只能上传一个视频')
        continue
      }
      if (isVideo && form.value.imageUrls.length > 0) {
        toastError('不能同时上传图片和视频')
        continue
      }
      if (!isVideo && form.value.videoUrl) {
        toastError('不能同时上传图片和视频')
        continue
      }

      const endpoint = isVideo ? '/upload/video' : '/upload/image'
      const formData = new FormData()
      formData.append('file', file)
      
      const { data } = await http.post(endpoint, formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      if (data.code === 200) {
        if (isVideo) {
          form.value.videoUrl = data.data.url
        } else {
          form.value.imageUrls.push(data.data.url)
        }
      } else {
        toastError(data.message || '上传失败')
      }
    }
  } catch (e) {
    toastError(e.response?.data?.message || '网络错误')
  } finally {
    uploadingMedia.value = false
    if (fileInputRef.value) {
      fileInputRef.value.value = ''
    }
  }
}

function removeImage(index) {
  form.value.imageUrls.splice(index, 1)
}

function removeVideo() {
  form.value.videoUrl = ''
}

async function loadCategories() {
  try {
    const { data } = await http.get('/forum/categories')
    if (data.code === 200) {
      categories.value = data.data ?? []
      if (categories.value.length > 0) {
        form.value.categoryId = categories.value[0].id
      }
    }
  } catch (e) {
    toastError('加载分类失败')
  }
}

async function submitPost() {
  if (uploadingMedia.value) return
  if (!form.value.title.trim()) {
    toastError('请输入帖子标题')
    return
  }
  if (!form.value.content.trim()) {
    toastError('请输入帖子内容')
    return
  }
  
  loading.value = true
  try {
    const formData = new FormData()
    formData.append('categoryId', form.value.categoryId)
    formData.append('title', form.value.title.trim())
    formData.append('content', form.value.content.trim())
    
    if (form.value.imageUrls.length > 0) {
      formData.append('imageUrls', form.value.imageUrls.join(','))
    }
    if (form.value.videoUrl) {
      formData.append('videoUrl', form.value.videoUrl)
    }

    const { data } = await http.post('/forum/post', formData)
    if (data.code === 200) {
      success('发布成功')
      await refreshCurrentUser(http)
      router.push(`/post/${data.data.id || data.data}`)
    } else {
      toastError(data.message || '发布失败')
    }
  } catch (e) {
    toastError(e.response?.data?.message || '网络错误')
  } finally {
    loading.value = false
  }
}

onMounted(loadCategories)
</script>

<template>
  <div class="page create-page">
    <header class="page-hero">
      <h1 class="page-hero-title">发布新主题</h1>
      <p class="page-hero-desc">在这里分享你的见解与热爱</p>
    </header>

    <div class="panel">
      <form @submit.prevent="submitPost" class="create-form">
        <div class="form-group">
          <label>选择分区</label>
          <select v-model="form.categoryId" class="form-input">
            <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
          </select>
        </div>
        
        <div class="form-group">
          <label>帖子标题</label>
          <input 
            v-model="form.title" 
            type="text" 
            class="form-input" 
            placeholder="用一句话概括你想说的话..." 
            maxlength="100" 
          />
        </div>

        <div class="form-group">
          <label>正文内容</label>
          <RichTextEditor v-model="form.content" placeholder="展开讲讲你的想法..." />
        </div>

        <!-- Media Upload Section -->
        <div class="form-group media-section">
          <div class="media-actions">
            <button type="button" class="btn-media" @click="triggerFileInput('image')" :disabled="uploadingMedia || !!form.videoUrl">
              <IconImage :size="18" /> 添加图片
            </button>
            <button type="button" class="btn-media" @click="triggerFileInput('video')" :disabled="uploadingMedia || form.imageUrls.length > 0 || !!form.videoUrl">
              <IconVideo :size="18" /> 添加视频
            </button>
            <input type="file" ref="fileInputRef" class="hidden-file-input" @change="handleFileUpload" multiple />
            <span v-if="uploadingMedia" class="uploading-text">上传中...</span>
          </div>

          <!-- Preview Images -->
          <div v-if="form.imageUrls.length > 0" class="media-preview-list">
            <div v-for="(img, index) in form.imageUrls" :key="index" class="media-preview-item">
              <img :src="resolveAssetUrl(img)" alt="uploaded image" />
              <button type="button" class="btn-remove" @click="removeImage(index)">
                <IconX :size="14" />
              </button>
            </div>
          </div>

          <!-- Preview Video -->
          <div v-if="form.videoUrl" class="media-preview-list">
            <div class="media-preview-item video-preview">
              <video :src="resolveAssetUrl(form.videoUrl)" controls></video>
              <button type="button" class="btn-remove" @click="removeVideo">
                <IconX :size="14" />
              </button>
            </div>
          </div>
        </div>

        <div class="form-actions">
          <button type="button" class="btn btn-ghost" @click="router.back()">取消</button>
          <button type="submit" class="btn btn-primary" :disabled="loading || uploadingMedia">
            {{ loading ? '发布中...' : uploadingMedia ? '等待上传完成...' : '立即发布' }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<style scoped>
.create-page {
  max-width: 800px;
  margin: 0 auto;
  padding: 0 1.25rem 4rem;
}
.page-hero { margin-bottom: 1.5rem; }
.page-hero-title { font-family: 'DM Serif Display', serif; font-size: 1.85rem; margin: 0 0 .4rem; color: var(--text); }
.page-hero-desc { margin: 0; color: var(--muted); font-size: .95rem; }

.panel {
  background: var(--surface);
  border-radius: 16px;
  border: 1px solid var(--border);
  box-shadow: 0 12px 36px rgba(0, 0, 0, 0.04);
  padding: 2rem;
}

.create-form { display: flex; flex-direction: column; gap: 1.5rem; }
.form-group { display: flex; flex-direction: column; gap: .6rem; }
.form-group label { font-weight: 600; font-size: .95rem; color: var(--text); }
.form-input {
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: .75rem 1rem;
  font: inherit;
  width: 100%;
  background: var(--surface);
  transition: border-color .2s, box-shadow .2s;
}
.form-input:focus { outline: none; border-color: var(--accent); box-shadow: 0 0 0 2px rgba(194, 8, 6, .12); }
select.form-input { cursor: pointer; }

.hidden-file-input {
  position: absolute;
  width: 0;
  height: 0;
  opacity: 0;
  z-index: -1;
  overflow: hidden;
}

.media-section { margin-top: .5rem; }
.media-actions { display: flex; gap: 1rem; align-items: center; margin-bottom: 1rem; }
.btn-media {
  display: flex;
  align-items: center;
  gap: .4rem;
  background: var(--surface-hover);
  border: 1px solid var(--border);
  padding: .5rem 1rem;
  border-radius: 8px;
  color: var(--text);
  font-weight: 500;
  font-size: .9rem;
  cursor: pointer;
  transition: all .2s;
}
.btn-media:hover:not(:disabled) {
  border-color: var(--accent);
  color: var(--accent);
}
.btn-media:disabled {
  opacity: .5;
  cursor: not-allowed;
}
.uploading-text { color: var(--accent); font-size: .9rem; font-weight: 500; animation: pulse 1.5s infinite; }

.media-preview-list {
  display: flex;
  flex-wrap: wrap;
  gap: 1rem;
}
.media-preview-item {
  position: relative;
  width: 120px;
  height: 120px;
  border-radius: 10px;
  overflow: hidden;
  border: 1px solid var(--border);
  background: #000;
}
.media-preview-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.video-preview {
  width: 240px;
  height: 160px;
}
.video-preview video {
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: #000;
}
.btn-remove {
  position: absolute;
  top: 6px;
  right: 6px;
  background: rgba(0, 0, 0, 0.6);
  color: white;
  border: none;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background 0.2s;
}
.btn-remove:hover {
  background: rgba(194, 8, 6, 0.9);
}

@keyframes pulse {
  0% { opacity: .6; }
  50% { opacity: 1; }
  100% { opacity: .6; }
}

.form-actions { display: flex; justify-content: flex-end; gap: 1rem; margin-top: 1rem; }
.btn {
  border: none;
  border-radius: 10px;
  padding: .75rem 1.5rem;
  font: inherit;
  font-weight: 600;
  cursor: pointer;
  transition: all .2s;
}
.btn:disabled { opacity: .6; cursor: not-allowed; }
.btn-primary { background: var(--accent); color: #fff; }
.btn-primary:hover:not(:disabled) { transform: translateY(-1px); box-shadow: 0 4px 12px rgba(194, 8, 6, .2); }
.btn-ghost { background: transparent; color: var(--muted); }
.btn-ghost:hover { background: rgba(0, 0, 0, .05); color: var(--text); }
</style>