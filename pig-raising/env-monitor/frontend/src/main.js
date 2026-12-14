import { createApp } from 'vue';
import ElementPlus from 'element-plus';
import 'element-plus/dist/index.css';
import * as echarts from 'echarts';

import App from './App.vue';
import './style.css';

// 原型依赖的全局图表库（供 src/prototype/charts.js 使用）
window.echarts = echarts;

// 原型业务模块（按依赖顺序加载，均为全局副作用模块）
import './prototype/data.js';
import './prototype/charts.js';
import './prototype/views-core.js';
import './prototype/views-alarm.js';
import './prototype/views-device.js';
import './prototype/views-biz.js';
import './prototype/views-report.js';
import './prototype/views-system.js';
import './prototype/app.js';

createApp(App).use(ElementPlus).mount('#app');
