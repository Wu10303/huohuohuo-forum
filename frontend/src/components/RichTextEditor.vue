<script setup>
import { ref, onMounted, watch } from 'vue'
import { sanitizeHtml } from '../utils/sanitize'

const props = defineProps({
  modelValue: {
    type: String,
    default: ''
  },
  placeholder: {
    type: String,
    default: '分享你的想法...'
  }
})

const emit = defineEmits(['update:modelValue'])

const editorRef = ref(null)

const execCmd = (cmd, arg = null) => {
  document.execCommand(cmd, false, arg)
  editorRef.value.focus()
  updateValue()
}

const updateValue = () => {
  if (editorRef.value) {
    // 提交前净化，避免把带事件属性 / 脚本的 HTML 写进数据库
    emit('update:modelValue', sanitizeHtml(editorRef.value.innerHTML))
  }
}

const handlePaste = (e) => {
  e.preventDefault()
  const text = e.clipboardData.getData('text/plain')
  document.execCommand('insertText', false, text)
}

onMounted(() => {
  if (editorRef.value && props.modelValue) {
    editorRef.value.innerHTML = sanitizeHtml(props.modelValue)
  }
})

// 父组件把内容置空（取消回复 / 发布成功）时同步清空 DOM，否则编辑器会残留旧文本。
// 只在「新值为空且 DOM 非空」时动手，避免输入过程中反复重写 DOM 造成光标跳动。
watch(() => props.modelValue, (val) => {
  if (!val && editorRef.value && editorRef.value.innerHTML) {
    editorRef.value.innerHTML = ''
  }
})
</script>

<template>
  <div class="rich-editor">
    <div class="toolbar">
      <button type="button" @click="execCmd('bold')" title="加粗" class="tool-btn"><b>B</b></button>
      <button type="button" @click="execCmd('italic')" title="斜体" class="tool-btn"><i>I</i></button>
      <button type="button" @click="execCmd('underline')" title="下划线" class="tool-btn"><u>U</u></button>
      <span class="divider"></span>
      <button type="button" @click="execCmd('insertUnorderedList')" title="无序列表" class="tool-btn">• 列表</button>
      <button type="button" @click="execCmd('insertOrderedList')" title="有序列表" class="tool-btn">1. 列表</button>
    </div>
    <div
      class="editor-content"
      contenteditable="true"
      ref="editorRef"
      @input="updateValue"
      @paste="handlePaste"
      :data-placeholder="placeholder"
    ></div>
  </div>
</template>

<style scoped>
.rich-editor {
  border: 1px solid var(--border);
  border-radius: 10px;
  overflow: hidden;
  background: var(--surface);
  display: flex;
  flex-direction: column;
}
.rich-editor:focus-within {
  border-color: var(--accent);
  box-shadow: 0 0 0 2px rgba(194, 8, 6, 0.12);
}
.toolbar {
  display: flex;
  gap: 4px;
  padding: 8px;
  border-bottom: 1px solid var(--border);
  background: var(--surface-hover);
  flex-wrap: wrap;
}
.tool-btn {
  border: none;
  background: transparent;
  padding: 4px 8px;
  border-radius: 6px;
  cursor: pointer;
  color: var(--text);
  font-size: 14px;
  transition: background 0.2s;
}
.tool-btn:hover {
  background: rgba(0, 0, 0, 0.05);
}
.divider {
  width: 1px;
  background: var(--border);
  margin: 4px;
}
.editor-content {
  min-height: 150px;
  padding: 12px;
  outline: none;
  line-height: 1.6;
  color: var(--text);
  font-size: 15px;
  overflow-y: auto;
}
.editor-content:empty:before {
  content: attr(data-placeholder);
  color: var(--muted);
  pointer-events: none;
  display: block; /* For Firefox */
}
</style>