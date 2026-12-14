<template>
  <section class="card" :class="{ 'card--flat': flat }">
    <header v-if="title || $slots.extra" class="card__head">
      <div class="card__title-wrap">
        <h3 class="card__title">{{ title }}</h3>
        <p v-if="desc" class="card__desc">{{ desc }}</p>
      </div>
      <div class="card__extra">
        <slot name="extra" />
      </div>
    </header>
    <div class="card__body">
      <slot />
    </div>
  </section>
</template>

<script setup>
defineProps({
  title: { type: String, default: '' },
  desc: { type: String, default: '' },
  flat: { type: Boolean, default: false }
})
</script>

<style scoped>
.card {
  background: #fff;
  border-radius: 14px;
  box-shadow: 0 1px 2px rgba(13, 43, 38, 0.04), 0 10px 26px rgba(13, 43, 38, 0.05);
  padding: 16px 18px 18px;
  min-width: 0;
}
.card--flat {
  box-shadow: none;
  border: 1px solid #e9eff4;
}
.card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}
.card__title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #16323f;
  letter-spacing: 0.2px;
}
.card__title-wrap {
  min-width: 0;
}
.card__desc {
  margin: 4px 0 0;
  font-size: 12px;
  color: #93a7b4;
}
.card__extra {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}
</style>
