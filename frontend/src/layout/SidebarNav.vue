<template>

  <aside
    class="sidebar-nav"
    :class="{ collapsed: isCollapsed, resizing }"
    :style="{ width: sidebarWidth + 'px', background }"
  >

    <!-- =================================================
         Logo
    ================================================== -->

    <div class="sidebar-logo">

      <div class="logo-icon">
        {{ emoji }}
      </div>

      <div
        class="logo-text"
        :class="{ hidden: isCollapsed }"
      >
        <div class="logo-title">
          {{ title }}
        </div>

        <div class="logo-subtitle">
          {{ subtitle }}
        </div>
      </div>

    </div>


    <!-- =================================================
         菜单
    ================================================== -->

    <div
      ref="menuScrollRef"
      class="menu-scroll"
      @scroll="onMenuScroll"
    >

      <!-- 滑动式选中指示器 -->
      <div
        class="active-indicator"
        :style="indicatorStyle"
      />

      <div
        ref="listRef"
        class="menu-list"
      >

        <TransitionGroup
          name="nav-drag"
          tag="div"
          class="nav-entries"
        >

          <div
            v-for="(item, index) in orderedItems"
            :key="item.key"
            class="nav-entry"
            :class="{
              'is-group': isGroup(item),
              dragging: dragKey === item.key
            }"
            :draggable="!isCollapsed"
            @dragstart="onDragStart($event, index, item)"
            @dragover.prevent="onDragOver(index)"
            @drop.prevent
            @dragend="onDragEnd"
            @mouseenter="onEntryEnter($event, item)"
            @mouseleave="onEntryLeave"
          >

            <!-- 分组 -->
            <template v-if="isGroup(item)">

              <button
                type="button"
                class="nav-item nav-group-header"
                :class="{
                  'is-parent-active': groupHasActive(item),
                  'is-open': isGroupOpen(item)
                }"
                @click="onGroupClick(item, $event)"
              >

                <el-icon class="nav-icon">
                  <component :is="iconOf(item.icon)" />
                </el-icon>

                <span class="nav-label">
                  {{ item.label }}
                </span>

                <el-icon class="nav-arrow">
                  <ArrowDown />
                </el-icon>

                <el-icon
                  class="drag-handle"
                  @click.stop.prevent
                >
                  <Rank />
                </el-icon>

              </button>

              <div
                class="nav-children"
                :class="{ open: isGroupOpen(item) }"
              >
                <div class="nav-children-inner">

                  <button
                    v-for="(child, cIndex) in visibleChildren(item)"
                    :key="child.key"
                    type="button"
                    class="nav-item nav-sub-item"
                    :class="{ 'is-active': isActive(child) }"
                    :data-path="child.path"
                    :style="{ '--i': cIndex + '' }"
                    @click="navigate(child.path)"
                  >

                    <el-icon class="nav-icon">
                      <component :is="iconOf(child.icon)" />
                    </el-icon>

                    <span class="nav-label">
                      {{ child.label }}
                    </span>

                  </button>

                </div>
              </div>

            </template>

            <!-- 普通菜单项 -->
            <template v-else>

              <button
                type="button"
                class="nav-item"
                :class="{ 'is-active': isActive(item) }"
                :data-path="item.path"
                :title="isCollapsed ? item.label : ''"
                @click="navigate(item.path)"
              >

                <el-icon class="nav-icon">
                  <component :is="iconOf(item.icon)" />
                </el-icon>

                <span class="nav-label">
                  {{ item.label }}
                </span>

                <el-icon
                  class="drag-handle"
                  @click.stop.prevent
                >
                  <Rank />
                </el-icon>

              </button>

            </template>

          </div>

        </TransitionGroup>

      </div>

    </div>


    <!-- =================================================
         折叠按钮
    ================================================== -->

    <div class="sidebar-footer">

      <button
        type="button"
        class="collapse-btn"
        :title="isCollapsed ? '展开侧边栏' : '收起侧边栏'"
        @click="toggleCollapse"
      >

        <el-icon>
          <Expand v-if="isCollapsed" />
          <Fold v-else />
        </el-icon>

        <span
          v-if="!isCollapsed"
          class="collapse-label"
        >
          收起菜单
        </span>

      </button>

    </div>


    <!-- =================================================
         拖拽调整宽度
    ================================================== -->

    <div
      v-if="!isCollapsed"
      class="resize-handle"
      title="拖拽调整菜单宽度"
      @mousedown.prevent="startResize"
    />


    <!-- =================================================
         收起状态下的悬浮二级菜单
    ================================================== -->

    <Teleport to="body">

      <Transition name="flyout">

        <div
          v-if="flyout.visible"
          class="nav-flyout"
          :style="{
            top: flyout.top + 'px',
            left: flyout.left + 'px',
            background
          }"
          @mouseenter="cancelFlyoutClose"
          @mouseleave="scheduleFlyoutClose"
        >

          <div class="nav-flyout-title">
            {{ flyout.label }}
          </div>

          <div class="nav-flyout-list">

            <button
              v-for="child in flyout.children"
              :key="child.key"
              type="button"
              class="nav-flyout-item"
              :class="{ 'is-active': isActive(child) }"
              @click="onFlyoutItemClick(child)"
            >

              <el-icon class="nav-icon">
                <component :is="iconOf(child.icon)" />
              </el-icon>

              <span>
                {{ child.label }}
              </span>

            </button>

          </div>

        </div>

      </Transition>

    </Teleport>

  </aside>

</template>


<script setup>

import {
  computed,
  nextTick,
  onBeforeUnmount,
  onMounted,
  reactive,
  ref,
  watch
} from 'vue'

import {
  useRoute,
  useRouter
} from 'vue-router'

import {
  ArrowDown,
  Bell,
  Calendar,
  Checked,
  Collection,
  DataAnalysis,
  Delete,
  Document,
  DocumentAdd,
  Download,
  EditPen,
  Expand,
  Files,
  Fold,
  FolderChecked,
  House,
  Medal,
  Menu,
  OfficeBuilding,
  Rank,
  Tickets,
  Trophy,
  Upload,
  User,
  UserFilled
} from '@element-plus/icons-vue'


const props = defineProps({

  items: {
    type: Array,
    required: true
  },

  title: {
    type: String,
    default: '学生综合测评系统'
  },

  subtitle: {
    type: String,
    default: ''
  },

  emoji: {
    type: String,
    default: '🎓'
  },

  background: {
    type: String,
    default: '#304156'
  },

  storageKey: {
    type: String,
    default: 'sidebar'
  },

  defaultWidth: {
    type: Number,
    default: 230
  }

})


const router = useRouter()

const route = useRoute()


/* =========================================================
   图标映射
========================================================= */

const iconMap = {

  ArrowDown,
  Bell,
  Calendar,
  Checked,
  Collection,
  DataAnalysis,
  Delete,
  Document,
  DocumentAdd,
  Download,
  EditPen,
  Files,
  FolderChecked,
  House,
  Medal,
  Menu,
  OfficeBuilding,
  Rank,
  Tickets,
  Trophy,
  Upload,
  User,
  UserFilled

}

function iconOf(name) {

  return iconMap[name] || Collection

}


/* =========================================================
   尺寸与持久化
========================================================= */

const DEFAULT_WIDTH = props.defaultWidth

const COLLAPSED_WIDTH = 76

const MIN_WIDTH = 190

const MAX_WIDTH = 420


function readStorage(key, fallback) {

  try {

    const raw =
      localStorage.getItem(`${props.storageKey}:${key}`)

    return raw === null ? fallback : raw

  } catch (error) {

    return fallback

  }

}

function writeStorage(key, value) {

  try {

    localStorage.setItem(
      `${props.storageKey}:${key}`,
      String(value)
    )

  } catch (error) {

    // 忽略存储异常

  }

}


const isCollapsed = ref(false)

const storedWidth = ref(DEFAULT_WIDTH)

const resizing = ref(false)

const sidebarWidth = computed(() => {

  return isCollapsed.value
    ? COLLAPSED_WIDTH
    : storedWidth.value

})


const customOrder = ref([])


/* =========================================================
   菜单排序（拖拽排序结果）
========================================================= */

const orderedItems = computed(() => {

  const list = Array.isArray(props.items)
    ? props.items
    : []

  if (!customOrder.value.length) {

    return list

  }

  const byKey =
    new Map(
      list.map(item => [item.key, item])
    )

  const result = []

  customOrder.value.forEach(key => {

    if (byKey.has(key)) {

      result.push(byKey.get(key))

      byKey.delete(key)

    }

  })

  list.forEach(item => {

    if (byKey.has(item.key)) {

      result.push(item)

      byKey.delete(item.key)

    }

  })

  return result

})


/* =========================================================
   分组 / 选中判断
========================================================= */

function isGroup(item) {

  return Boolean(
    item &&
    Array.isArray(item.children) &&
    item.children.length > 0
  )

}

function visibleChildren(item) {

  return item && Array.isArray(item.children)
    ? item.children
    : []

}

function isActive(item) {

  return Boolean(
    item &&
    item.path &&
    route.path === item.path
  )

}

function groupHasActive(item) {

  return visibleChildren(item).some(
    child => isActive(child)
  )

}


/* =========================================================
   手风琴式分组展开
========================================================= */

const openGroupKeys = ref([])

function isGroupOpen(item) {

  return openGroupKeys.value.includes(item.key)

}

function toggleGroup(item) {

  if (openGroupKeys.value.includes(item.key)) {

    openGroupKeys.value =
      openGroupKeys.value.filter(key => key !== item.key)

  } else {

    /*
     * 手风琴：同一时间只展开一个分组
     */
    openGroupKeys.value = [item.key]

  }

  nextTick(() => {

    measureIndicator()

    setTimeout(measureIndicator, 340)

  })

}

function syncActiveGroup() {

  const activeGroup =
    props.items.find(
      item =>
        isGroup(item) &&
        visibleChildren(item).some(child => isActive(child))
    )

  if (
    activeGroup &&
    !openGroupKeys.value.includes(activeGroup.key)
  ) {

    openGroupKeys.value = [activeGroup.key]

  }

}


/* =========================================================
   导航
========================================================= */

function navigate(path) {

  if (!path) {

    return

  }

  closeFlyout()

  if (route.path !== path) {

    router.push(path)

  }

}


/* =========================================================
   滑动式选中指示器
========================================================= */

const menuScrollRef = ref(null)

const listRef = ref(null)

const indicator = reactive({
  visible: false,
  top: 0,
  height: 0
})

const indicatorStyle = computed(() => ({

  transform: `translateY(${indicator.top}px)`,

  height: `${indicator.height}px`,

  opacity:
    isCollapsed.value || !indicator.visible
      ? 0
      : 1

}))

function measureIndicator() {

  const container = menuScrollRef.value

  if (!container || isCollapsed.value) {

    indicator.visible = false

    return

  }

  const el =
    container.querySelector('.nav-item.is-active')

  if (!el) {

    indicator.visible = false

    return

  }

  const containerRect =
    container.getBoundingClientRect()

  const elRect =
    el.getBoundingClientRect()

  const top =
    elRect.top - containerRect.top + container.scrollTop

  if (
    Math.abs(indicator.top - top) > 0.5 ||
    Math.abs(indicator.height - elRect.height) > 0.5
  ) {

    indicator.top = top

    indicator.height = elRect.height

  }

  indicator.visible = true

}

function updateIndicator() {

  nextTick(measureIndicator)

}

function onMenuScroll() {

  closeFlyout()

}


/* =========================================================
   折叠
========================================================= */

function toggleCollapse() {

  isCollapsed.value = !isCollapsed.value

  writeStorage('collapsed', isCollapsed.value)

  if (!isCollapsed.value) {

    closeFlyout()

  }

  nextTick(() => {

    measureIndicator()

  })

}


/* =========================================================
   分组点击（展开 / 收起 / 悬浮菜单）
========================================================= */

function onGroupClick(item, event) {

  if (isCollapsed.value) {

    toggleOrShowFlyout(item, event)

    return

  }

  toggleGroup(item)

}


/* =========================================================
   收起状态下的悬浮二级菜单
========================================================= */

const flyout = reactive({
  visible: false,
  label: '',
  children: [],
  top: 0,
  left: 0,
  groupKey: null
})

let flyoutTimer = null

function clearFlyoutTimer() {

  if (flyoutTimer) {

    clearTimeout(flyoutTimer)

    flyoutTimer = null

  }

}

function cancelFlyoutClose() {

  clearFlyoutTimer()

}

function scheduleFlyoutClose() {

  clearFlyoutTimer()

  flyoutTimer = setTimeout(() => {

    closeFlyout()

  }, 160)

}

function closeFlyout() {

  clearFlyoutTimer()

  flyout.visible = false

  flyout.groupKey = null

}

function positionFlyout(item, event) {

  const el = event?.currentTarget || event?.target

  const children = visibleChildren(item)

  const estimatedHeight =
    52 + children.length * 44

  let top = 80

  let left = COLLAPSED_WIDTH + 10

  if (el && typeof el.getBoundingClientRect === 'function') {

    const rect = el.getBoundingClientRect()

    top = Math.max(
      12,
      Math.min(
        rect.top,
        window.innerHeight - estimatedHeight - 12
      )
    )

    left = rect.right + 10

  }

  flyout.top = top

  flyout.left = left

  flyout.label = item.label

  flyout.children = children

  flyout.groupKey = item.key

  flyout.visible = true

}

function showFlyout(item, event) {

  if (!isCollapsed.value) {

    return

  }

  const children = visibleChildren(item)

  if (!children.length) {

    return

  }

  clearFlyoutTimer()

  positionFlyout(item, event)

}

function toggleOrShowFlyout(item, event) {

  if (
    flyout.visible &&
    flyout.groupKey === item.key
  ) {

    closeFlyout()

    return

  }

  showFlyout(item, event)

}

function onEntryEnter(event, item) {

  if (!isCollapsed.value) {

    return

  }

  if (!isGroup(item)) {

    return

  }

  clearFlyoutTimer()

  showFlyout(item, event)

}

function onEntryLeave() {

  if (!isCollapsed.value) {

    return

  }

  scheduleFlyoutClose()

}

function onFlyoutItemClick(child) {

  navigate(child.path)

  closeFlyout()

}


/* =========================================================
   拖拽排序
========================================================= */

const dragKey = ref(null)

const dragIndex = ref(null)

let dragActivated = false

function onDragStart(event, index, item) {

  if (isCollapsed.value) {

    event.preventDefault()

    return

  }

  dragKey.value = item.key

  dragIndex.value = index

  dragActivated = true

  closeFlyout()

  if (event.dataTransfer) {

    event.dataTransfer.effectAllowed = 'move'

    event.dataTransfer.setData('text/plain', item.key)

  }

}

function onDragOver(index) {

  if (dragIndex.value === null || dragIndex.value === index) {

    return

  }

  const keys =
    orderedItems.value.map(item => item.key)

  const movedKey = keys[dragIndex.value]

  if (movedKey === undefined) {

    return

  }

  keys.splice(dragIndex.value, 1)

  keys.splice(index, 0, movedKey)

  customOrder.value = keys

  dragIndex.value = index

  updateIndicator()

}

function onDragEnd() {

  if (dragActivated && customOrder.value.length) {

    writeStorage(
      'order',
      JSON.stringify(customOrder.value)
    )

  }

  dragActivated = false

  dragKey.value = null

  dragIndex.value = null

  updateIndicator()

}


/* =========================================================
   拖拽调整宽度
========================================================= */

let resizeStartX = 0

let resizeStartWidth = 0

function startResize(event) {

  if (isCollapsed.value) {

    return

  }

  resizing.value = true

  resizeStartX = event.clientX

  resizeStartWidth = storedWidth.value

  document.body.classList.add('sidebar-resizing')

  window.addEventListener('mousemove', onResizeMove)

  window.addEventListener('mouseup', stopResize)

}

function onResizeMove(event) {

  if (!resizing.value) {

    return

  }

  const nextWidth =
    resizeStartWidth + event.clientX - resizeStartX

  storedWidth.value = Math.min(
    MAX_WIDTH,
    Math.max(MIN_WIDTH, nextWidth)
  )

}

function stopResize() {

  if (!resizing.value) {

    return

  }

  resizing.value = false

  document.body.classList.remove('sidebar-resizing')

  window.removeEventListener('mousemove', onResizeMove)

  window.removeEventListener('mouseup', stopResize)

  writeStorage('width', storedWidth.value)

}


/* =========================================================
   生命周期
========================================================= */

let resizeObserver = null

function onWindowResize() {

  closeFlyout()

}

onMounted(() => {

  /*
   * 恢复本地偏好：折叠状态 / 宽度 / 排序
   */
  isCollapsed.value =
    readStorage('collapsed', 'false') === 'true'

  const savedWidth =
    Number(readStorage('width', ''))

  if (
    Number.isFinite(savedWidth) &&
    savedWidth >= MIN_WIDTH &&
    savedWidth <= MAX_WIDTH
  ) {

    storedWidth.value = savedWidth

  }

  try {

    const raw = readStorage('order', '')

    if (raw) {

      const parsed = JSON.parse(raw)

      if (Array.isArray(parsed)) {

        customOrder.value =
          parsed.filter(key => typeof key === 'string')

      }

    }

  } catch (error) {

    customOrder.value = []

  }

  syncActiveGroup()

  updateIndicator()


  /*
   * 菜单高度变化（展开 / 收起分组）时刷新指示器
   */
  if (typeof ResizeObserver !== 'undefined' && listRef.value) {

    resizeObserver = new ResizeObserver(() => {

      measureIndicator()

    })

    resizeObserver.observe(listRef.value)

  }

  window.addEventListener('resize', onWindowResize)

})

onBeforeUnmount(() => {

  clearFlyoutTimer()

  if (resizeObserver) {

    resizeObserver.disconnect()

    resizeObserver = null

  }

  window.removeEventListener('resize', onWindowResize)

  window.removeEventListener('mousemove', onResizeMove)

  window.removeEventListener('mouseup', stopResize)

  document.body.classList.remove('sidebar-resizing')

})

watch(
  () => route.path,
  () => {

    syncActiveGroup()

    closeFlyout()

    updateIndicator()

    setTimeout(measureIndicator, 340)

  }
)

watch(
  () => props.items,
  () => {

    syncActiveGroup()

    updateIndicator()

  },
  { deep: true }
)

watch(isCollapsed, () => {

  updateIndicator()

  setTimeout(measureIndicator, 320)

})

</script>


<style scoped>

/* =========================================================
   侧边栏容器
========================================================= */

.sidebar-nav {
  position: relative;
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  height: 100vh;
  color: #fff;
  overflow: hidden;
  transition: width .28s cubic-bezier(.4, 0, .2, 1);
  z-index: 20;
}

.sidebar-nav.resizing {
  transition: none;
}

:global(body.sidebar-resizing) {
  cursor: col-resize;
  user-select: none;
}


/* =========================================================
   Logo
========================================================= */

.sidebar-logo {
  min-height: 76px;
  padding: 14px 16px;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  gap: 10px;
  border-bottom: 1px solid rgba(255, 255, 255, .08);
  transition: padding .25s ease;
}

.sidebar-nav.collapsed .sidebar-logo {
  padding: 14px 0;
  justify-content: center;
}

.logo-icon {
  font-size: 26px;
  line-height: 1;
  flex: 0 0 auto;
}

.logo-text {
  min-width: 0;
  max-width: 190px;
  overflow: hidden;
  white-space: nowrap;
  opacity: 1;
  transition:
    opacity .16s ease,
    max-width .28s ease;
}

.logo-text.hidden {
  opacity: 0;
  max-width: 0;
}

.logo-title {
  font-size: 17px;
  font-weight: 700;
  letter-spacing: .3px;
}

.logo-subtitle {
  margin-top: 3px;
  font-size: 12px;
  color: #aeb8c4;
}


/* =========================================================
   菜单滚动区
========================================================= */

.menu-scroll {
  position: relative;
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 8px 0 12px;
  scrollbar-width: thin;
  scrollbar-color: rgba(255, 255, 255, .18) transparent;
}

.menu-scroll::-webkit-scrollbar {
  width: 6px;
}

.menu-scroll::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, .18);
  border-radius: 3px;
}

.menu-list {
  position: relative;
}

.nav-entries {
  display: flex;
  flex-direction: column;
}


/* =========================================================
   滑动式选中指示器
========================================================= */

.active-indicator {
  position: absolute;
  left: 8px;
  right: 8px;
  top: 0;
  border-radius: 10px;
  background: linear-gradient(90deg, #409eff, #3a8ee6);
  box-shadow: 0 6px 16px rgba(64, 158, 255, .35);
  pointer-events: none;
  z-index: 0;
  transition:
    transform .32s cubic-bezier(.34, 1.2, .64, 1),
    height .24s ease,
    opacity .2s ease;
}


/* =========================================================
   菜单项
========================================================= */

.nav-entry {
  position: relative;
  user-select: none;
}

.nav-entry.dragging {
  opacity: .4;
}

.nav-item {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 12px;
  width: calc(100% - 16px);
  height: 48px;
  margin: 3px 8px;
  padding: 0 14px;
  box-sizing: border-box;
  border: none;
  border-radius: 10px;
  background: transparent;
  color: #bfcbd9;
  font-size: 15px;
  text-align: left;
  cursor: pointer;
  transition:
    background .18s ease,
    color .18s ease,
    padding .25s ease;
}

.nav-item:hover {
  background: rgba(255, 255, 255, .08);
  color: #fff;
}

.nav-item.is-active {
  color: #fff;
}

.nav-item.is-parent-active {
  color: #fff;
}

.nav-icon {
  flex: 0 0 auto;
  font-size: 18px;
  transition: margin .25s ease;
}

.nav-label {
  flex: 1;
  min-width: 0;
  max-width: 180px;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  transition:
    opacity .16s ease,
    transform .22s ease,
    max-width .26s ease;
}

.nav-entry:hover .nav-label {
  transform: translateX(2px);
}


/* =========================================================
   收起状态：文字退场、图标对齐
========================================================= */

.sidebar-nav.collapsed .nav-item {
  padding: 0;
  gap: 0;
  justify-content: center;
}

.sidebar-nav.collapsed .nav-label {
  max-width: 0;
  opacity: 0;
  transform: translateX(-8px);
  pointer-events: none;
}

.sidebar-nav.collapsed .nav-icon {
  margin: 0;
}

.sidebar-nav.collapsed .nav-entry:hover .nav-label {
  transform: translateX(-8px);
}

.sidebar-nav.collapsed .nav-arrow,
.sidebar-nav.collapsed .drag-handle {
  display: none;
}

.sidebar-nav.collapsed .nav-children {
  display: none;
}


/* =========================================================
   分组箭头 / 子公司展开
========================================================= */

.nav-arrow {
  flex: 0 0 auto;
  font-size: 13px;
  color: #8b98a9;
  transition: transform .28s ease, color .2s ease;
}

.nav-group-header.is-open .nav-arrow {
  transform: rotate(180deg);
  color: #fff;
}

.nav-children {
  display: grid;
  grid-template-rows: 0fr;
  transition:
    grid-template-rows .32s cubic-bezier(.4, 0, .2, 1);
}

.nav-children.open {
  grid-template-rows: 1fr;
}

.nav-children-inner {
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.nav-sub-item {
  height: 42px;
  margin-top: 2px;
  margin-bottom: 2px;
  padding-left: 32px;
  font-size: 14px;
  opacity: 0;
  transform: translateY(-8px);
  transition:
    opacity .22s ease,
    transform .22s ease,
    background .18s ease,
    color .18s ease;
  transition-delay: calc(var(--i, 0) * 40ms);
}

.nav-children.open .nav-sub-item {
  opacity: 1;
  transform: translateY(0);
}


/* =========================================================
   拖拽排序（FLIP 让位动画）
========================================================= */

.drag-handle {
  flex: 0 0 auto;
  font-size: 14px;
  color: rgba(255, 255, 255, .4);
  opacity: 0;
  cursor: grab;
  transition: opacity .18s ease, color .18s ease;
}

.nav-entry:hover .drag-handle {
  opacity: 1;
}

.drag-handle:hover {
  color: rgba(255, 255, 255, .85);
}

.nav-entry:active .drag-handle {
  cursor: grabbing;
}

.nav-drag-move {
  transition: transform .22s cubic-bezier(.4, 0, .2, 1);
}


/* =========================================================
   底部折叠按钮
========================================================= */

.sidebar-footer {
  padding: 8px;
  border-top: 1px solid rgba(255, 255, 255, .08);
}

.collapse-btn {
  width: 100%;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: none;
  border-radius: 8px;
  background: rgba(255, 255, 255, .05);
  color: #bfcbd9;
  font-size: 13px;
  cursor: pointer;
  transition: background .18s ease, color .18s ease;
}

.collapse-btn:hover {
  background: rgba(255, 255, 255, .13);
  color: #fff;
}

.collapse-btn .el-icon {
  font-size: 17px;
}

.collapse-label {
  white-space: nowrap;
}


/* =========================================================
   拖拽调整宽度手柄
========================================================= */

.resize-handle {
  position: absolute;
  top: 0;
  right: 0;
  width: 6px;
  height: 100%;
  cursor: col-resize;
  z-index: 5;
}

.resize-handle::after {
  content: '';
  position: absolute;
  top: 0;
  right: 0;
  width: 2px;
  height: 100%;
  background: transparent;
  transition: background .2s ease;
}

.resize-handle:hover::after,
.sidebar-nav.resizing .resize-handle::after,
:global(body.sidebar-resizing) .resize-handle::after {
  background: #409eff;
}


/* =========================================================
   悬浮二级菜单
========================================================= */

.nav-flyout {
  position: fixed;
  z-index: 4000;
  min-width: 200px;
  max-width: 280px;
  padding: 8px;
  border-radius: 12px;
  color: #fff;
  border: 1px solid rgba(255, 255, 255, .08);
  box-shadow: 0 14px 36px rgba(0, 0, 0, .35);
}

.nav-flyout-title {
  padding: 6px 10px 8px;
  font-size: 12px;
  letter-spacing: .5px;
  color: #9fb0c4;
}

.nav-flyout-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.nav-flyout-item {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 42px;
  padding: 0 12px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #bfcbd9;
  font-size: 14px;
  text-align: left;
  cursor: pointer;
  transition: background .16s ease, color .16s ease;
}

.nav-flyout-item .nav-icon {
  font-size: 16px;
}

.nav-flyout-item:hover {
  background: rgba(255, 255, 255, .08);
  color: #fff;
}

.nav-flyout-item.is-active {
  background: #409eff;
  color: #fff;
}

.flyout-enter-active,
.flyout-leave-active {
  transition: opacity .16s ease, transform .16s ease;
}

.flyout-enter-from,
.flyout-leave-to {
  opacity: 0;
  transform: translateX(-6px);
}


/* =========================================================
   移动端隐藏侧边栏（改用抽屉菜单）
========================================================= */

@media (max-width: 768px) {

  .sidebar-nav {
    display: none;
  }

}

</style>
