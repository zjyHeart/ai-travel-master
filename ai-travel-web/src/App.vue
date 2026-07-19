<template>
  <main class="shell">
    <aside class="planner">
      <div class="brand"><span class="brand-mark">✦</span><span>途灵</span></div>
      <p class="eyebrow">AI TRAVEL PLANNER</p>
      <h1>从一句想去，<br><em>到一段旅程。</em></h1>
      <p class="intro">告诉我你的出发地、预算和偏好，我会陪你把行程一步步聊出来。</p>

      <form class="trip-form" @submit.prevent="startPlanning">
        <label>从哪里出发<input v-model.trim="form.departureCity" placeholder="例如：上海" /></label>
        <label>去往哪里<input v-model.trim="form.destinationCity" placeholder="例如：成都" /></label>
        <div class="two-cols">
          <label>出发日期<input v-model="form.departureDate" type="date" /></label>
          <label>返程日期<input v-model="form.returnDate" type="date" /></label>
        </div>
        <div class="two-cols">
          <label>同行人数<input v-model.number="form.travelers" type="number" min="1" max="20" /></label>
          <label>总预算（元）<input v-model.number="form.budget" type="number" min="0" placeholder="5000" /></label>
        </div>
        <label>旅行偏好<input v-model.trim="form.preferences" placeholder="美食、人文、自然、亲子…" /></label>
        <label>旅行节奏
          <select v-model="form.pace"><option>轻松</option><option>适中</option><option>紧凑</option></select>
        </label>
        <button class="primary" :disabled="streaming"><span>✦</span> 生成初版行程</button>
      </form>
      <section class="harness-panel">
        <p class="panel-title">AGENT HARNESS</p>
        <div v-if="!harnessEvents.length" class="harness-empty">生成初版行程后，这里会显示 Agent 的执行轨迹。</div>
        <ol v-else class="harness-events">
          <li v-for="event in harnessEvents" :key="event.timestamp"><i></i><span>{{ event.stage }}</span><small>{{ event.message }}</small></li>
        </ol>
      </section>
      <p class="fine-print">行程中的实时票价、天气和营业状态需在出行前核验。</p>
    </aside>

    <section class="conversation">
      <header>
        <div><p class="eyebrow">YOUR TRIP</p><h2>{{ tripTitle }}</h2></div>
        <div class="header-actions">
          <button class="export" :disabled="streaming || exporting" @click="exportPdf">{{ exporting ? '正在整理旅行计划…' : '↓ 导出旅行计划' }}</button>
          <div class="status" :class="{ active: streaming }"><i></i>{{ streaming ? '正在规划' : '随时可问' }}</div>
        </div>
      </header>

      <div ref="messageBox" class="messages">
        <article v-for="message in messages" :key="message.id" class="message" :class="message.role">
          <div class="avatar">{{ message.role === 'assistant' ? '✦' : '我' }}</div>
          <div class="bubble">
            <p class="message-label">{{ message.role === 'assistant' ? '途灵旅行助手' : '你' }}</p>
            <div v-if="message.role === 'assistant'" class="content markdown" v-html="renderMarkdown(message.content)"></div>
            <div v-else class="content">{{ message.content }}</div>
            <span v-if="message.streaming" class="cursor">▋</span>
          </div>
        </article>
      </div>

      <form class="composer" @submit.prevent="sendQuestion">
        <textarea v-model="question" :disabled="streaming" rows="1" placeholder="继续问：第三天改轻松一些，预算少 500 元…" @keydown.enter.exact.prevent="sendQuestion"></textarea>
        <button class="send" :disabled="streaming || !question.trim()" aria-label="发送">↑</button>
      </form>
    </section>
  </main>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import DOMPurify from 'dompurify'
import MarkdownIt from 'markdown-it'

const API_BASE = import.meta.env.VITE_API_BASE ?? '/api'
const markdown = new MarkdownIt({ breaks: true, linkify: true, typographer: true })
const messageBox = ref(null)
const question = ref('')
const streaming = ref(false)
const exporting = ref(false)
const harnessEvents = ref([])
const conversationId = ref(crypto.randomUUID())
const messages = ref([{ id: crypto.randomUUID(), role: 'assistant', content: '你好，我是途灵。告诉我想去的地方，或在左侧填写旅行需求，我会为你规划一段可执行的旅程。' }])
const form = ref({ departureCity: '', destinationCity: '', departureDate: '', returnDate: '', travelers: 2, budget: null, preferences: '', pace: '轻松' })
let eventSource

const tripTitle = computed(() => form.value.destinationCity ? `${form.value.destinationCity} 旅行计划` : '开始规划你的下一段旅程')

watch(messages, async () => {
  await nextTick()
  if (messageBox.value) messageBox.value.scrollTop = messageBox.value.scrollHeight
}, { deep: true })

function startPlanning() {
  if (!form.value.departureCity || !form.value.destinationCity) {
    addAssistant('请先填写出发地和目的地，我们再开始规划。')
    return
  }
  const f = form.value
  const prompt = `请为我制定旅行初版方案：从${f.departureCity}前往${f.destinationCity}，${f.departureDate || '日期待定'}至${f.returnDate || '日期待定'}，${f.travelers || 1}人，预算${f.budget || '待定'}元，偏好${f.preferences || '待补充'}，节奏${f.pace}。请按天给出行程、预算和预订清单。`
  streamHarness(prompt)
}

function sendQuestion() {
  const content = question.value.trim()
  if (!content || streaming.value) return
  question.value = ''
  streamAnswer(content)
}

function streamAnswer(content) {
  if (eventSource) eventSource.close()
  messages.value.push({ id: crypto.randomUUID(), role: 'user', content })
  const assistant = { id: crypto.randomUUID(), role: 'assistant', content: '', streaming: true }
  messages.value.push(assistant)
  // 从响应式数组中取回 Proxy；后续必须更新它，Vue 才会在每个 SSE chunk 到达时立即渲染。
  const streamingMessage = messages.value[messages.value.length - 1]
  streaming.value = true
  const url = `${API_BASE}/travel/chat/stream?message=${encodeURIComponent(content)}&conversationId=${encodeURIComponent(conversationId.value)}`
  eventSource = new EventSource(url)
  eventSource.onmessage = (event) => { streamingMessage.content += event.data }
  eventSource.onerror = () => {
    streamingMessage.streaming = false
    streaming.value = false
    eventSource.close()
    if (!streamingMessage.content) streamingMessage.content = '连接中断。请确认后端已启动在 8124 端口，并检查 DeepSeek API Key。'
  }
}

function streamHarness(content) {
  if (eventSource) eventSource.close()
  harnessEvents.value = []
  messages.value.push({ id: crypto.randomUUID(), role: 'user', content })
  const assistant = { id: crypto.randomUUID(), role: 'assistant', content: '', streaming: true }
  messages.value.push(assistant)
  // Harness 与普通对话共用同一条流式渲染逻辑，避免 token 在结束后才一次性显示。
  const streamingMessage = messages.value[messages.value.length - 1]
  streaming.value = true
  const url = `${API_BASE}/travel/harness/stream?message=${encodeURIComponent(content)}&conversationId=${encodeURIComponent(conversationId.value)}`
  eventSource = new EventSource(url)
  eventSource.onmessage = (event) => {
    const harnessEvent = JSON.parse(event.data)
    if (harnessEvent.type === 'token') streamingMessage.content += harnessEvent.message
    else harnessEvents.value.push(harnessEvent)
    if (harnessEvent.type === 'complete') {
      streamingMessage.streaming = false
      streaming.value = false
      eventSource.close()
    }
  }
  eventSource.onerror = () => {
    streamingMessage.streaming = false
    streaming.value = false
    eventSource.close()
    if (!streamingMessage.content) streamingMessage.content = 'Harness 执行中断。请确认后端服务和 DeepSeek API Key。'
  }
}

async function exportPdf() {
  if (streaming.value) return
  exporting.value = true
  try {
    const response = await fetch(`${API_BASE}/travel/conversations/${encodeURIComponent(conversationId.value)}/pdf`, { method: 'POST' })
    if (!response.ok) throw new Error('导出请求失败')
    const result = await response.json()
    const pdfResponse = await fetch(`${API_BASE}${result.downloadUrl}`)
    if (!pdfResponse.ok) throw new Error('PDF 下载失败')
    const blobUrl = URL.createObjectURL(await pdfResponse.blob())
    const link = document.createElement('a')
    link.href = blobUrl
    link.download = result.fileName || '旅行计划.pdf'
    document.body.appendChild(link)
    link.click()
    link.remove()
    URL.revokeObjectURL(blobUrl)
  } catch (error) {
    addAssistant('PDF 导出失败，请确认 DeepSeek API Key 和后端服务均正常。')
  } finally {
    exporting.value = false
  }
}

function addAssistant(content) { messages.value.push({ id: crypto.randomUUID(), role: 'assistant', content }) }

function renderMarkdown(content) {
  // 大模型偶尔会输出“##标题”而不是标准 Markdown 的“## 标题”，渲染前自动修正。
  const normalized = (content ?? '').replace(/^(\s{0,3}#{1,6})(?=\S)/gm, '$1 ')
  return DOMPurify.sanitize(markdown.render(normalized))
}
</script>

<style>
@import url('https://fonts.googleapis.com/css2?family=DM+Mono&family=Noto+Serif+SC:wght@500;600;700&family=Space+Grotesk:wght@400;500;600&display=swap');
* { box-sizing: border-box; }
body { margin: 0; color: #203a36; background: #f3f1e8; font-family: 'Space Grotesk', 'Microsoft YaHei', sans-serif; }
.shell { min-height: 100vh; display: grid; grid-template-columns: minmax(310px, 36%) 1fr; }
.planner { padding: 42px clamp(28px, 5vw, 74px); background: #d8ead8; border-right: 1px solid #bbd0bf; }
.brand { display: flex; gap: 9px; align-items: center; font: 600 22px 'Noto Serif SC', serif; }.brand-mark { color: #ec6844; font-size: 26px; }
.eyebrow { margin: 31px 0 9px; color: #5b7870; font: 11px 'DM Mono', monospace; letter-spacing: .12em; }
h1,h2 { margin: 0; font-family: 'Noto Serif SC', serif; letter-spacing: -.04em; } h1 { font-size: clamp(34px, 4vw, 51px); line-height: 1.18; } h1 em { color: #e16746; font-style: normal; }.intro { max-width: 380px; line-height: 1.7; color: #557068; }
.trip-form { margin-top: 28px; display: grid; gap: 13px; } label { display: grid; gap: 6px; color: #557068; font-size: 12px; } input,select,textarea { width: 100%; border: 1px solid #b7cec0; border-radius: 9px; outline: none; background: #f8faf4; color: #203a36; font: inherit; padding: 11px 12px; } input:focus,select:focus,textarea:focus { border-color: #e16746; box-shadow: 0 0 0 3px #e1674630; }.two-cols { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }.primary { border: 0; border-radius: 9px; padding: 13px; background: #214a43; color: #fffdf7; cursor: pointer; font: 500 14px inherit; transition: transform .2s,background .2s; }.primary:hover { background: #173c35; transform: translateY(-1px); }.primary:disabled,.send:disabled { cursor: wait; opacity: .6; }.fine-print { color: #6b827b; font-size: 11px; line-height: 1.5; }
.harness-panel { margin-top:24px; padding:13px; border:1px solid #b9d0bd; border-radius:10px; background:#e6f1e3; }.panel-title { margin:0 0 8px; color:#41665d; font:10px 'DM Mono',monospace; letter-spacing:.12em; }.harness-empty { color:#6c837b; font-size:11px; line-height:1.5; }.harness-events { display:grid; gap:8px; margin:0; padding:0; list-style:none; }.harness-events li { display:grid; grid-template-columns:8px 68px 1fr; gap:7px; align-items:start; color:#58736a; font-size:10px; }.harness-events i { width:7px; height:7px; margin-top:3px; border-radius:50%; background:#e16746; }.harness-events span { color:#294f47; font-weight:600; }.harness-events small { font-size:10px; line-height:1.35; }
.conversation { min-width: 0; display: flex; flex-direction: column; height: 100vh; }.conversation header { min-height: 112px; display: flex; justify-content: space-between; align-items: center; padding: 26px clamp(25px, 5vw, 72px); border-bottom: 1px solid #d9d7ce; background: #fbfaf5; }.conversation header .eyebrow { margin: 0 0 5px; }h2 { font-size: clamp(23px, 3vw, 31px); }.header-actions { display:flex; align-items:center; gap:10px; }.export { border:1px solid #bfd2c5; border-radius:999px; padding:8px 11px; background:#fffdf7; color:#31594f; cursor:pointer; font:12px inherit; }.export:hover:not(:disabled) { border-color:#e16746; color:#d95539; }.export:disabled { opacity:.55; cursor:wait; }.status { padding:8px 11px; border-radius:999px; background:#e5e5df; color:#63736f; font-size:12px; }.status i { display:inline-block; width:7px;height:7px;border-radius:50%;background:#9da9a5;margin-right:6px; }.status.active { background:#dcefd9;color:#356b45; }.status.active i { background:#51a165; box-shadow: 0 0 0 4px #51a1652a; }
.messages { flex: 1; overflow-y: auto; padding: 32px clamp(25px, 6vw, 96px); }.message { display: flex; gap: 12px; max-width: 780px; margin: 0 0 25px; }.message.user { margin-left: auto; flex-direction: row-reverse; }.avatar { flex: 0 0 32px; height:32px; display:grid;place-items:center;border-radius:50%;color:#fff;background:#274c45;font-size:13px; }.user .avatar { background:#e16746; }.bubble { max-width: min(660px, 80vw); }.message-label { margin: 1px 0 7px; color:#789087;font:10px 'DM Mono',monospace;letter-spacing:.08em; }.user .message-label { text-align:right; }.content { white-space:pre-wrap; overflow-wrap:anywhere; padding: 14px 16px; border-radius: 4px 16px 16px; background:#fffdf7; box-shadow: 0 4px 18px #22443d0c; line-height:1.7; font-size:14px; }.user .content { border-radius:16px 4px 16px 16px; color:#fff; background:#285d55; }.cursor { color:#e16746; animation:blink .8s infinite; }@keyframes blink {50%{opacity:0}}
.markdown { white-space:normal; }.markdown > :first-child { margin-top:0; }.markdown > :last-child { margin-bottom:0; }.markdown h1,.markdown h2,.markdown h3 { margin:1.1em 0 .45em; font-family:'Noto Serif SC',serif; line-height:1.35; }.markdown h1 { font-size:1.35em; }.markdown h2 { font-size:1.2em; }.markdown h3 { font-size:1.05em; }.markdown p { margin:.6em 0; }.markdown ul,.markdown ol { margin:.65em 0; padding-left:1.4em; }.markdown li + li { margin-top:.28em; }.markdown strong { color:#df5e40; }.markdown code { padding:.15em .35em; border-radius:4px; background:#e9eee7; color:#1b5d51; font:12px 'DM Mono',monospace; }.markdown pre { overflow:auto; margin:.8em 0; padding:12px; border-radius:8px; background:#173d36; color:#e8f0e9; }.markdown pre code { padding:0; background:transparent; color:inherit; }.markdown blockquote { margin:.7em 0; padding:.25em 0 .25em .8em; border-left:3px solid #e16746; color:#5b6f69; }.markdown a { color:#d95539; }.markdown table { display:block; overflow-x:auto; max-width:100%; border-collapse:collapse; margin:.8em 0; }.markdown th,.markdown td { padding:7px 9px; border:1px solid #d6ded6; text-align:left; white-space:nowrap; }.markdown th { background:#e9f0e8; }
.composer { display:flex; gap:10px; padding:18px clamp(25px, 5vw, 72px) 24px; border-top:1px solid #d9d7ce; background:#fbfaf5; }.composer textarea { min-height:49px; max-height:130px; resize:vertical; background:#fff; padding:14px; }.send { width:49px; border:0; border-radius:12px; background:#e16746; color:white; font-size:24px; cursor:pointer; }
@media (max-width: 760px) { .shell { display:block; }.planner { padding:26px 22px; border:0; }.planner .intro,.fine-print { display:none; }.trip-form { grid-template-columns:1fr 1fr; }.trip-form>label:nth-child(1),.trip-form>label:nth-child(2),.trip-form>label:nth-child(5),.trip-form>label:nth-child(6),.primary { grid-column:1/-1; }.conversation { height:75vh; min-height:600px; }.conversation header { min-height:80px; padding:18px 22px; }.messages { padding:24px 20px; }.composer { padding:14px 20px; } }
</style>
