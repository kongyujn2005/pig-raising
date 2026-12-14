<template>
  <div class="kpi" :class="`kpi--${tone}`">
    <div class="kpi__top">
      <span class="kpi__label">{{ label }}</span>
      <span class="kpi__icon"><el-icon><component :is="icon" /></el-icon></span>
    </div>
    <div class="kpi__value">
      <span class="num">{{ value }}</span>
      <span v-if="unit" class="kpi__unit">{{ unit }}</span>
    </div>
    <div class="kpi__foot">
      <span v-if="trend !== null && trend !== undefined" class="kpi__trend" :class="trend >= 0 ? 'is-up' : 'is-down'">
        <el-icon><component :is="trend >= 0 ? 'Top' : 'Bottom'" /></el-icon>{{ Math.abs(trend) }}%
      </span>
      <span class="kpi__sub">{{ sub }}</span>
    </div>
  </div>
</template>

<script setup>
defineProps({
  label: { type: String, required: true },
  value: { type: [String, Number], required: true },
  unit: { type: String, default: '' },
  sub: { type: String, default: '' },
  trend: { type: Number, default: null },
  tone: { type: String, default: 'green' },
  icon: { type: String, default: 'DataLine' }
})
</script>

<style scoped>
.kpi {
  position: relative;
  background: #fff;
  border-radius: 14px;
  padding: 16px 18px 14px;
  box-shadow: 0 1px 2px rgba(13, 43, 38, 0.04), 0 10px 26px rgba(13, 43, 38, 0.05);
  overflow: hidden;
}
.kpi::after {
  content: '';
  position: absolute;
  inset: 0 auto 0 0;
  width: 3px;
  background: var(--tone-color);
}
.kpi--green { --tone-color: #14a06b; --tone-soft: #e8f6ef; }
.kpi--blue { --tone-color: #2f7fe0; --tone-soft: #eaf2fd; }
.kpi--amber { --tone-color: #f5a524; --tone-soft: #fef5e6; }
.kpi--red { --tone-color: #f0433c; --tone-soft: #fdeceb; }
.kpi--violet { --tone-color: #8b5cf6; --tone-soft: #f1ecfe; }

.kpi__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.kpi__label {
  font-size: 13px;
  color: #7b93a2;
  letter-spacing: 0.2px;
}
.kpi__icon {
  width: 26px;
  height: 26px;
  border-radius: 8px;
  display: grid;
  place-items: center;
  background: var(--tone-soft);
  color: var(--tone-color);
  font-size: 14px;
}
.kpi__value {
  margin-top: 10px;
  display: flex;
  align-items: baseline;
  gap: 4px;
}
.kpi__value .num {
  font-size: 28px;
  font-weight: 700;
  color: #16323f;
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
}
.kpi__unit {
  font-size: 12px;
  color: #93a7b4;
}
.kpi__foot {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}
.kpi__trend {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-weight: 600;
}
.kpi__trend.is-up { color: #e05252; }
.kpi__trend.is-down { color: #14a06b; }
.kpi__sub { color: #9aadb9; }
</style>
