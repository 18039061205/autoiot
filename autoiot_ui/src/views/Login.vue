<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import AppLogo from '@/components/AppLogo.vue'

const store = useUserStore()
const router = useRouter()
const route = useRoute()

const form = reactive({ userName: '', password: '' })
const loading = ref(false)
const entering = ref(false)

async function submit() {
  if (!form.userName.trim() || !form.password.trim()) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    await store.login({ userName: form.userName.trim(), password: form.password })
    entering.value = true
    ElMessage.success('登录成功')
    await new Promise((resolve) => window.setTimeout(resolve, 720))
    const redirect = route.query.redirect as string | undefined
    await router.push(redirect || '/home')
  } catch {
    // 错误信息由请求拦截器统一提示
  } finally {
    loading.value = false
    entering.value = false
  }
}
</script>

<template>
  <div class="login-experience" :class="{ 'is-entering': entering }">
    <div class="login-noise"></div>

    <section class="login-showcase">
      <div class="showcase-glow glow-one"></div>
      <div class="showcase-glow glow-two"></div>

      <div class="showcase-top">
        <div class="showcase-brand">
          <AppLogo />
          <span>AutoIoT</span>
        </div>
        <span class="showcase-edition">Intelligence · 2026</span>
      </div>

      <div class="showcase-copy">
        <p class="showcase-kicker">CONNECTED INTELLIGENCE</p>
        <h1>连接万物，<br />洞见每一次在线。</h1>
        <p>从项目到设备，让复杂的物联世界变得清晰、安静且触手可及。</p>
      </div>

      <div class="orbit-scene" aria-hidden="true">
        <div class="orbit orbit-outer"></div>
        <div class="orbit orbit-middle"></div>
        <div class="orbit orbit-inner"></div>
        <div class="orbit-core">
          <span></span>
        </div>
        <i class="orbit-dot dot-one"></i>
        <i class="orbit-dot dot-two"></i>
        <i class="orbit-dot dot-three"></i>
        <div class="signal-card signal-top">
          <span class="signal-icon"><Connection /></span>
          <span><small>Network</small><strong>稳定在线</strong></span>
        </div>
        <div class="signal-card signal-bottom">
          <span class="signal-number">99.9<small>%</small></span>
          <span><small>Availability</small><strong>持续可见</strong></span>
        </div>
      </div>

      <div class="showcase-foot">
        <span><i></i> 实时感知</span>
        <span><i></i> 安全连接</span>
        <span><i></i> 统一管理</span>
      </div>
    </section>

    <section class="login-access">
      <div class="login-panel">
        <div class="login-panel-head">
          <span class="panel-eyebrow">AUTOIOT WORKSPACE</span>
          <h2>欢迎回来</h2>
          <p>登录你的物联工作台，继续管理项目与设备。</p>
        </div>

        <el-form class="login-form" label-position="top" autocomplete="off" @submit.prevent="submit">
          <el-form-item label="账号">
            <el-input
              v-model="form.userName"
              class="login-input"
              placeholder="请输入登录名"
              size="large"
              clearable
              autocomplete="username"
            >
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="密码">
            <el-input
              v-model="form.password"
              class="login-input"
              type="password"
              placeholder="请输入密码"
              size="large"
              show-password
              autocomplete="current-password"
              @keyup.enter="submit"
            >
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-button
            type="primary"
            size="large"
            class="login-submit"
            :loading="loading"
            :disabled="entering"
            @click="submit"
          >
            <span>{{ loading ? '正在连接' : '进入工作台' }}</span>
            <el-icon v-if="!loading"><Right /></el-icon>
          </el-button>
        </el-form>

        <div class="login-trust">
          <el-icon><Lock /></el-icon>
          <span>受保护的连接 · 登录状态将在本地安全保存</span>
        </div>
      </div>

      <p class="login-copyright">AutoIoT Connected Operations Platform</p>
    </section>

    <div class="enter-transition">
      <AppLogo />
      <span>正在进入 AutoIoT</span>
    </div>
  </div>
</template>

<style scoped>
.login-experience {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(420px, 0.88fr);
  min-height: 100vh;
  overflow: hidden;
  background: #f5f5f7;
}

.login-noise {
  position: absolute;
  z-index: 20;
  inset: 0;
  pointer-events: none;
  opacity: 0.025;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 180 180' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='.9' numOctaves='2' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)' opacity='.85'/%3E%3C/svg%3E");
}

.login-showcase {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  padding: 42px 56px;
  overflow: hidden;
  color: #f5f5f7;
  background:
    radial-gradient(circle at 70% 35%, rgba(0, 113, 227, 0.28), transparent 30%),
    radial-gradient(circle at 20% 85%, rgba(121, 90, 255, 0.2), transparent 34%),
    #050506;
  animation: showcase-in 0.9s cubic-bezier(0.22, 1, 0.36, 1) both;
}

.showcase-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(12px);
  pointer-events: none;
}

.glow-one {
  top: -18%;
  right: -12%;
  width: 420px;
  height: 420px;
  background: rgba(0, 113, 227, 0.16);
  animation: glow-breathe 8s ease-in-out infinite;
}

.glow-two {
  bottom: -22%;
  left: 5%;
  width: 360px;
  height: 360px;
  background: rgba(112, 72, 255, 0.13);
  animation: glow-breathe 10s ease-in-out infinite reverse;
}

.showcase-top {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  animation: rise-in 0.8s 0.12s both;
}

.showcase-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 17px;
  font-weight: 650;
  letter-spacing: -0.02em;
}

.showcase-edition {
  color: rgba(255, 255, 255, 0.42);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.14em;
}

.showcase-copy {
  position: relative;
  z-index: 3;
  max-width: 650px;
  margin-top: 10vh;
  animation: rise-in 0.9s 0.24s both;
}

.showcase-kicker {
  margin: 0 0 20px;
  color: #72b7ff;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.2em;
}

.showcase-copy h1 {
  margin: 0;
  font-size: clamp(48px, 5.1vw, 82px);
  font-weight: 680;
  line-height: 1.02;
  letter-spacing: -0.055em;
}

.showcase-copy > p:last-child {
  max-width: 480px;
  margin: 26px 0 0;
  color: rgba(245, 245, 247, 0.58);
  font-size: 17px;
  line-height: 1.7;
}

.orbit-scene {
  position: absolute;
  right: -70px;
  bottom: -75px;
  width: 530px;
  height: 530px;
  opacity: 0.92;
}

.orbit {
  position: absolute;
  top: 50%;
  left: 50%;
  border: 1px solid rgba(255, 255, 255, 0.13);
  border-radius: 50%;
  transform: translate(-50%, -50%);
}

.orbit-outer {
  width: 100%;
  height: 100%;
  border-style: dashed;
  animation: orbit-spin 28s linear infinite;
}

.orbit-middle {
  width: 72%;
  height: 72%;
  border-color: rgba(78, 164, 255, 0.25);
  animation: orbit-spin 20s linear infinite reverse;
}

.orbit-inner {
  width: 44%;
  height: 44%;
  animation: orbit-spin 15s linear infinite;
}

.orbit-core {
  position: absolute;
  top: 50%;
  left: 50%;
  display: grid;
  width: 94px;
  height: 94px;
  place-items: center;
  border: 1px solid rgba(255, 255, 255, 0.24);
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.06);
  box-shadow:
    0 0 80px rgba(0, 113, 227, 0.36),
    inset 0 0 30px rgba(255, 255, 255, 0.08);
  backdrop-filter: blur(10px);
  transform: translate(-50%, -50%);
}

.orbit-core span {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 0 34px #5cb0ff;
  animation: core-pulse 3s ease-in-out infinite;
}

.orbit-dot {
  position: absolute;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 0 18px rgba(93, 178, 255, 0.95);
}

.dot-one {
  top: 14%;
  left: 34%;
  animation: dot-pulse 2.8s 0.2s infinite;
}

.dot-two {
  top: 63%;
  right: 8%;
  width: 6px;
  height: 6px;
  animation: dot-pulse 3.4s infinite;
}

.dot-three {
  bottom: 12%;
  left: 34%;
  width: 5px;
  height: 5px;
  animation: dot-pulse 2.6s 0.6s infinite;
}

.signal-card {
  position: absolute;
  z-index: 3;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 12px 15px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 17px;
  background: rgba(24, 24, 27, 0.58);
  box-shadow: 0 20px 55px rgba(0, 0, 0, 0.3);
  backdrop-filter: blur(22px) saturate(150%);
}

.signal-card small,
.signal-card strong {
  display: block;
}

.signal-card small {
  color: rgba(255, 255, 255, 0.44);
  font-size: 9px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.signal-card strong {
  margin-top: 3px;
  font-size: 12px;
  font-weight: 600;
}

.signal-icon {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border-radius: 11px;
  color: #fff;
  background: #0a84ff;
}

.signal-icon :deep(svg) {
  width: 17px;
  height: 17px;
}

.signal-top {
  top: 13%;
  right: 26%;
  animation: float-card 5s ease-in-out infinite;
}

.signal-bottom {
  bottom: 20%;
  left: 5%;
  animation: float-card 6s 1s ease-in-out infinite reverse;
}

.signal-number {
  font-size: 23px;
  font-weight: 650;
  letter-spacing: -0.05em;
}

.signal-number small {
  display: inline;
  font-size: 10px;
}

.showcase-foot {
  position: relative;
  z-index: 3;
  display: flex;
  gap: 26px;
  margin-top: auto;
  color: rgba(255, 255, 255, 0.5);
  font-size: 12px;
  animation: rise-in 0.8s 0.5s both;
}

.showcase-foot span {
  display: flex;
  align-items: center;
  gap: 8px;
}

.showcase-foot i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #39a5ff;
  box-shadow: 0 0 12px #39a5ff;
}

.login-access {
  position: relative;
  z-index: 4;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 48px;
  background:
    radial-gradient(circle at 90% 8%, rgba(0, 113, 227, 0.08), transparent 28%),
    #f5f5f7;
}

.login-panel {
  width: 100%;
  max-width: 420px;
  animation: panel-in 0.9s 0.22s cubic-bezier(0.22, 1, 0.36, 1) both;
}

.panel-eyebrow {
  color: #0071e3;
  font-size: 11px;
  font-weight: 750;
  letter-spacing: 0.16em;
}

.login-panel-head h2 {
  margin: 15px 0 8px;
  color: #1d1d1f;
  font-size: 42px;
  font-weight: 680;
  letter-spacing: -0.045em;
}

.login-panel-head p {
  margin: 0;
  color: #6e6e73;
  font-size: 15px;
  line-height: 1.6;
}

.login-form {
  margin-top: 38px;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 22px;
}

.login-form :deep(.el-form-item__label) {
  padding-bottom: 8px;
  color: #424245;
  font-size: 12px;
  font-weight: 650;
}

.login-input :deep(.el-input__wrapper) {
  min-height: 54px;
  padding: 0 17px;
  border: 1px solid transparent;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.84);
  box-shadow:
    0 1px 2px rgba(0, 0, 0, 0.03),
    inset 0 0 0 1px rgba(0, 0, 0, 0.07);
  transition: 0.25s ease;
}

.login-input :deep(.el-input__wrapper:hover) {
  background: #fff;
  box-shadow: inset 0 0 0 1px rgba(0, 0, 0, 0.14);
}

.login-input :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow:
    0 0 0 4px rgba(0, 113, 227, 0.1),
    inset 0 0 0 1.5px #0071e3;
}

.login-input :deep(.el-input__prefix) {
  margin-right: 7px;
  color: #86868b;
  font-size: 17px;
}

.login-submit {
  width: 100%;
  height: 56px;
  margin-top: 8px;
  border: 0;
  border-radius: 17px;
  font-size: 15px;
  font-weight: 650;
  letter-spacing: 0.01em;
  background: #111113;
  box-shadow: 0 14px 28px rgba(0, 0, 0, 0.2);
  transition: 0.25s ease;
}

.login-submit:hover,
.login-submit:focus {
  background: #0071e3;
  box-shadow: 0 16px 34px rgba(0, 113, 227, 0.28);
  transform: translateY(-1px);
}

.login-submit :deep(span) {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
}

.login-trust {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  margin-top: 24px;
  color: #86868b;
  font-size: 11px;
}

.login-copyright {
  position: absolute;
  bottom: 24px;
  margin: 0;
  color: #a1a1a6;
  font-size: 10px;
  letter-spacing: 0.04em;
}

.enter-transition {
  position: fixed;
  z-index: 30;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 14px;
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  background: rgba(5, 5, 6, 0.9);
  opacity: 0;
  pointer-events: none;
  backdrop-filter: blur(24px);
  transform: scale(1.04);
  transition: 0.45s cubic-bezier(0.22, 1, 0.36, 1);
}

.is-entering .enter-transition {
  opacity: 1;
  transform: scale(1);
}

.is-entering .login-panel {
  opacity: 0;
  transform: translateY(-10px) scale(0.97);
  transition: 0.35s ease;
}

.is-entering .login-showcase {
  transform: scale(1.025);
  transition: 0.55s cubic-bezier(0.22, 1, 0.36, 1);
}

@keyframes showcase-in {
  from { opacity: 0; clip-path: inset(0 100% 0 0); }
  to { opacity: 1; clip-path: inset(0); }
}

@keyframes panel-in {
  from { opacity: 0; transform: translateX(28px); }
  to { opacity: 1; transform: translateX(0); }
}

@keyframes rise-in {
  from { opacity: 0; transform: translateY(18px); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes orbit-spin {
  to { transform: translate(-50%, -50%) rotate(360deg); }
}

@keyframes glow-breathe {
  50% { opacity: 0.55; transform: scale(1.12); }
}

@keyframes core-pulse {
  50% { transform: scale(0.75); box-shadow: 0 0 46px #5cb0ff; }
}

@keyframes dot-pulse {
  50% { opacity: 0.35; transform: scale(0.7); }
}

@keyframes float-card {
  50% { transform: translateY(-9px); }
}

@media (max-width: 1020px) {
  .login-experience {
    grid-template-columns: 1fr;
  }

  .login-showcase {
    min-height: 420px;
    padding: 32px;
  }

  .showcase-copy {
    margin-top: 52px;
  }

  .showcase-copy h1 {
    font-size: 48px;
  }

  .showcase-foot {
    display: none;
  }

  .orbit-scene {
    right: -160px;
    bottom: -200px;
    transform: scale(0.78);
  }

  .login-access {
    min-height: auto;
    padding: 58px 28px 80px;
  }
}

@media (max-width: 620px) {
  .login-showcase {
    min-height: 360px;
    padding: 26px 22px;
  }

  .showcase-edition {
    display: none;
  }

  .showcase-copy {
    margin-top: 42px;
  }

  .showcase-copy h1 {
    font-size: 39px;
  }

  .showcase-copy > p:last-child {
    font-size: 14px;
  }

  .orbit-scene {
    right: -230px;
    bottom: -275px;
  }

  .login-access {
    padding: 46px 22px 76px;
  }

  .login-panel-head h2 {
    font-size: 34px;
  }

  .login-copyright {
    bottom: 18px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .login-experience *,
  .login-experience *::before,
  .login-experience *::after {
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
    transition-duration: 0.01ms !important;
  }
}
</style>
