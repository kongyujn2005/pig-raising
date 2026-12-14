<template>
  <div class="layout">
    <!-- 侧边导航 -->
    <aside class="sidebar">
      <div class="brand">
        <div class="brand__logo">
          <el-icon><TrendCharts /></el-icon>
        </div>
        <div class="brand__text">
          <strong>智慧养殖</strong>
          <span>数据统计与报表分析子系统</span>
        </div>
      </div>

      <div class="nav-group-title">分析模块</div>
      <nav class="nav">
        <router-link
          v-for="item in menus"
          :key="item.path"
          :to="item.path"
          class="nav__item"
          :class="{ 'is-active': isActive(item.path) }"
        >
          <el-icon class="nav__icon"><component :is="item.icon" /></el-icon>
          <span class="nav__label">{{ item.menu }}</span>
          <span v-if="item.module" class="nav__mod">{{ item.module.replace('模块', '') }}</span>
        </router-link>
      </nav>

      <div class="side-card">
        <div class="side-card__title">
          <el-icon><CircleCheck /></el-icon>数据链路正常
        </div>
        <p>监测单元 18 个 · 采集节点 {{ FARM.deviceCount }} 个</p>
        <div class="side-card__bar"><i :style="{ width: '97%' }" /></div>
        <span class="side-card__hint">最近同步 {{ syncTime }} · 在线 {{ FARM.onlineDevice }}</span>
      </div>

      <div class="sidebar__foot">
        <span>v1.0.0 · 课程演示版</span>
      </div>
    </aside>

    <!-- 主区域 -->
    <div class="main">
      <header class="topbar">
        <div class="topbar__title">
          <div class="topbar__crumbs">
            <span>数据统计与报表分析</span>
            <el-icon><ArrowRight /></el-icon>
            <span class="is-current">{{ route.meta.title }}</span>
          </div>
          <h1>{{ route.meta.title }}</h1>
          <p>{{ route.meta.desc }}</p>
        </div>

        <div class="topbar__actions">
          <div class="cat-switch" title="按养殖分类筛选">
            <button class="cat-btn" :class="{ 'is-on': !currentCategory }" @click="currentCategory = ''">全部</button>
            <button
              v-for="c in CATEGORIES"
              :key="c.key"
              class="cat-btn"
              :class="{ 'is-on': currentCategory === c.key }"
              :style="currentCategory === c.key ? { color: c.color, background: c.color + '14', borderColor: c.color + '55' } : null"
              @click="currentCategory = c.key"
            >
              {{ c.short }}
            </button>
          </div>
          <div class="live-pill"><i />实时数据</div>
          <div class="user">
            <div class="user__avatar">陶</div>
            <div class="user__info">
              <strong>陶玮</strong>
              <span>数据分析员 · 场长视角</span>
            </div>
          </div>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade-up" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { FARM } from '../mock/data'
import { fmtTime } from '../mock/data'
import { CATEGORIES, currentCategory } from '../store/ui'

const route = useRoute()

const menus = computed(() =>
  route.matched[0].children
    .filter((r) => r.meta?.menu)
    .map((r) => ({ path: '/' + r.path.replace(/^\//, ''), menu: r.meta.menu, icon: r.meta.icon, module: r.meta.module }))
)

const isActive = (path) => (path === '/' ? route.path === '/' : route.path.startsWith(path))

const syncTime = fmtTime(Date.now()).slice(5)
</script>

<style scoped>
.layout {
  display: flex;
  height: 100%;
  min-height: 100vh;
}

/* ---------------------------- 侧边栏 ---------------------------- */
.sidebar {
  width: 226px;
  flex-shrink: 0;
  background: linear-gradient(180deg, #0c2b25 0%, #10362e 48%, #0d2a25 100%);
  color: #cfe3da;
  display: flex;
  flex-direction: column;
  padding: 18px 14px 14px;
  position: relative;
}

.sidebar::after {
  content: '';
  position: absolute;
  right: 0;
  top: 12%;
  bottom: 12%;
  width: 1px;
  background: linear-gradient(180deg, transparent, rgba(20, 160, 107, 0.35), transparent);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 2px 6px 20px;
}

.brand__logo {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  font-size: 18px;
  color: #fff;
  background: linear-gradient(135deg, #17b177, #0d7a51);
  box-shadow: 0 6px 16px rgba(17, 177, 119, 0.35);
}

.brand__text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.brand__text strong {
  font-size: 15px;
  color: #f2fbf6;
  letter-spacing: 1px;
}

.brand__text span {
  font-size: 10.5px;
  color: #82a99a;
  letter-spacing: 0.2px;
}

.nav-group-title {
  font-size: 11px;
  color: #5f8b7c;
  letter-spacing: 2px;
  padding: 4px 10px 8px;
}

.nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nav__item {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 40px;
  padding: 0 12px;
  border-radius: 10px;
  color: #a9c7ba;
  text-decoration: none;
  font-size: 13.5px;
  transition: all 0.18s ease;
  position: relative;
}

.nav__item:hover {
  background: rgba(255, 255, 255, 0.06);
  color: #e8f5ef;
}

.nav__item.is-active {
  background: linear-gradient(90deg, rgba(20, 160, 107, 0.28), rgba(20, 160, 107, 0.06));
  color: #fff;
  font-weight: 600;
}

.nav__item.is-active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 18px;
  border-radius: 2px;
  background: #2fd39a;
}

.nav__icon {
  font-size: 15px;
}

.nav__label {
  flex: 1;
}

.nav__mod {
  font-size: 10px;
  color: #4e7c6c;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 4px;
  padding: 0 4px;
  line-height: 15px;
}

.nav__item.is-active .nav__mod {
  color: #7fd9b6;
  border-color: rgba(47, 211, 154, 0.35);
}

.side-card {
  margin-top: auto;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.07);
  border-radius: 12px;
  padding: 12px;
}

.side-card__title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #d8ede4;
}

.side-card__title .el-icon {
  color: #2fd39a;
}

.side-card p {
  margin: 8px 0 6px;
  font-size: 11.5px;
  color: #8fb3a5;
}

.side-card__bar {
  height: 4px;
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.1);
  overflow: hidden;
}

.side-card__bar i {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #14a06b, #2fd39a);
  border-radius: 4px;
}

.side-card__hint {
  display: block;
  margin-top: 7px;
  font-size: 11px;
  color: #6f9788;
}

.sidebar__foot {
  padding: 12px 6px 0;
  font-size: 11px;
  color: #4f7768;
  text-align: center;
}

/* ---------------------------- 主区域 ---------------------------- */
.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background:
    radial-gradient(1200px 420px at 12% -8%, rgba(20, 160, 107, 0.09), transparent 60%),
    radial-gradient(900px 420px at 92% -10%, rgba(47, 127, 224, 0.07), transparent 60%),
    var(--bg);
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 18px 26px 14px;
}

.topbar__crumbs {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #93a7b4;
}

.topbar__crumbs .is-current {
  color: var(--brand-dark);
  font-weight: 500;
}

.topbar__crumbs .el-icon {
  font-size: 10px;
}

.topbar__title h1 {
  margin: 6px 0 0;
  font-size: 22px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 0.3px;
}

.topbar__title p {
  margin: 5px 0 0;
  font-size: 12.5px;
  color: var(--text-3);
}

.topbar__actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.farm-pill {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 34px;
  padding: 0 12px;
  border-radius: 10px;
  background: #fff;
  font-size: 12.5px;
  color: var(--ink-2);
  box-shadow: 0 1px 2px rgba(13, 43, 38, 0.05), 0 6px 16px rgba(13, 43, 38, 0.05);
}

.cat-switch {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 4px;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 1px 2px rgba(13, 43, 38, 0.05), 0 6px 16px rgba(13, 43, 38, 0.05);
}

.cat-btn {
  height: 28px;
  padding: 0 12px;
  border: 1px solid transparent;
  border-radius: 9px;
  background: transparent;
  color: #6b8494;
  font-size: 12.5px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.16s ease;
}

.cat-btn:hover {
  background: #f4f8fa;
  color: var(--ink-2);
}

.cat-btn.is-on {
  background: var(--brand-soft);
  border-color: rgba(20, 160, 107, 0.35);
  color: var(--brand-dark);
  font-weight: 600;
}

.farm-pill .caret {
  font-size: 10px;
  color: #a6b7c1;
}

.live-pill {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 34px;
  padding: 0 12px;
  border-radius: 10px;
  background: rgba(20, 160, 107, 0.09);
  color: var(--brand-dark);
  font-size: 12.5px;
  font-weight: 500;
}

.live-pill i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #14a06b;
  box-shadow: 0 0 0 3px rgba(20, 160, 107, 0.18);
  animation: pulse 1.8s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.35; }
}

.user {
  display: flex;
  align-items: center;
  gap: 9px;
  height: 44px;
  padding: 0 14px 0 6px;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 1px 2px rgba(13, 43, 38, 0.05), 0 6px 16px rgba(13, 43, 38, 0.05);
}

.user__avatar {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  color: #fff;
  font-weight: 600;
  font-size: 14px;
  background: linear-gradient(135deg, #2f7fe0, #14a06b);
}

.user__info {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
}

.user__info strong {
  font-size: 13px;
  color: var(--ink);
}

.user__info span {
  font-size: 11px;
  color: var(--text-3);
}

.content {
  flex: 1;
  overflow: auto;
  padding: 4px 26px 24px;
}

.fade-up-enter-active,
.fade-up-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.fade-up-enter-from {
  opacity: 0;
  transform: translateY(6px);
}

.fade-up-leave-to {
  opacity: 0;
}
</style>
