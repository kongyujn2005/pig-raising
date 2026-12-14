import { computed, ref } from 'vue'
import { CATEGORY_MAP, CATEGORIES, UNITS } from '../mock/data'

/**
 * 轻量全局界面状态：当前查看的养殖分类（'' 表示全部）。
 * 顶栏的分类切换与各页面筛选共用同一个状态，避免每个页面各写一套。
 */
export const currentCategory = ref('')

export const currentCategoryName = computed(() =>
  currentCategory.value ? CATEGORY_MAP[currentCategory.value].name : '全部分类'
)

/** 当前分类下的监测单元 */
export const visibleUnits = computed(() =>
  UNITS.filter((u) => !currentCategory.value || u.category === currentCategory.value)
)

export { CATEGORIES }
