<template>

  <aside
    class="sidebar-nav"
    :class="{
      collapsed: isCollapsed,
      resizing,
      'is-dragging': Boolean(dragState)
    }"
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

      <!-- 顶部收起按钮（展开状态可见） -->
      <button
        v-if="!isCollapsed"
        type="button"
        class="collapse-icon-btn"
        title="收起侧边栏"
        @click="toggleCollapse"
      >
        <el-icon>
          <Fold />
        </el-icon>
      </button>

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

        <!-- =============================================
             收藏区（可将菜单项拖拽到这里，也可点击星标收藏）
        ============================================== -->

        <div
          v-show="!isCollapsed"
          class="favorites-section"
          :class="{
            'is-empty': favoriteItems.length === 0,
            'drop-active': favoriteDropActive
          }"
          data-favorites-drop="true"
        >

          <div class="favorites-header">
            <el-icon class="favorites-icon">
              <StarFilled />
            </el-icon>

            <span>收藏</span>

            <span
              v-if="favoriteItems.length"
              class="favorites-count"
            >
              {{ favoriteItems.length }}
            </span>
          </div>

          <div
            v-if="favoriteItems.length"
            class="favorites-list"
          >
            <div
              v-for="(fav, fIndex) in favoriteItems"
              :key="'fav-' + fav.key"
              class="favorite-entry"
              :data-fav-key="fav.key"
            >
              <button
                type="button"
                class="nav-item nav-fav-item"
                :class="{ 'is-active': isActive(fav) }"
                :data-path="fav.path"
                @pointerdown="onFavoriteItemPointerDown($event, fav, fIndex)"
                @click="navigate(fav.path)"
              >
                <el-icon class="nav-icon">
                  <component :is="iconOf(fav.icon)" />
                </el-icon>

                <span class="nav-label">
                  {{ fav.label }}
                </span>

                <el-icon
                  class="fav-remove"
                  title="取消收藏"
                  @click.stop.prevent="removeFavorite(fav.key)"
                  @pointerdown.stop
                >
                  <Close />
                </el-icon>

                <span
                  class="drag-handle"
                  title="拖动调整收藏顺序"
                  @pointerdown.stop="onFavoriteHandlePointerDown($event, fav, fIndex)"
                  @click.stop.prevent
                >
                  <svg
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2"
                    stroke-linecap="round"
                  >
                    <path d="M4 6h16M4 12h16M4 18h16" />
                  </svg>
                </span>
              </button>
            </div>
          </div>

          <div
            v-else
            class="favorites-empty"
          >
            拖拽菜单项到这里收藏
          </div>

        </div>


        <!-- =============================================
             一级菜单（可拖拽排序，拖入收藏区收藏）
        ============================================== -->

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
              dragging: dragState && dragState.key === item.key
            }"
            :data-entry-key="item.key"
            :data-entry-index="index"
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
                @pointerdown="onItemPointerDown($event, item, item, index, true)"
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

                <span
                  class="drag-handle"
                  title="拖动排序"
                  @pointerdown.stop="onHandlePointerDown($event, item, item, index, true)"
                  @click.stop.prevent
                >
                  <svg
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2"
                    stroke-linecap="round"
                  >
                    <path d="M4 6h16M4 12h16M4 18h16" />
                  </svg>
                </span>

              </button>

              <div
                class="nav-children"
                :class="{ open: isGroupOpen(item) }"
              >
                <TransitionGroup
                  name="nav-drag"
                  tag="div"
                  class="nav-children-inner"
                >

                  <button
                    v-for="(child, cIndex) in orderedChildren(item)"
                    :key="child.key"
                    type="button"
                    class="nav-item nav-sub-item"
                    :class="{ 'is-active': isActive(child) }"
                    :data-path="child.path"
                    :data-child-key="child.key"
                    :data-parent-key="item.key"
                    :style="{ '--i': cIndex + '' }"
                    @pointerdown="onItemPointerDown($event, child, item, index, false)"
                    @click="navigate(child.path)"
                  >

                    <el-icon class="nav-icon">
                      <component :is="iconOf(child.icon)" />
                    </el-icon>

                    <span class="nav-label">
                      {{ child.label }}
                    </span>

                    <el-icon
                      class="fav-toggle"
                      :class="{ 'is-fav': isFavorite(child.key) }"
                      :title="isFavorite(child.key) ? '取消收藏' : '收藏'"
                      @click.stop.prevent="toggleFavorite(child.key)"
                      @pointerdown.stop
                    >
                      <StarFilled v-if="isFavorite(child.key)" />
                      <Star v-else />
                    </el-icon>

                    <span
                      class="drag-handle"
                      title="拖动调整顺序 / 拖到收藏区收藏"
                      @pointerdown.stop="onHandlePointerDown($event, child, item, index, false)"
                      @click.stop.prevent
                    >
                      <svg
                        viewBox="0 0 24 24"
                        fill="none"
                        stroke="currentColor"
                        stroke-width="2"
                        stroke-linecap="round"
                      >
                        <path d="M4 6h16M4 12h16M4 18h16" />
                      </svg>
                    </span>

                  </button>

                </TransitionGroup>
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
                @pointerdown="onItemPointerDown($event, item, item, index, true)"
                @click="navigate(item.path)"
              >

                <el-icon class="nav-icon">
                  <component :is="iconOf(item.icon)" />
                </el-icon>

                <span class="nav-label">
                  {{ item.label }}
                </span>

                <el-icon
                  class="fav-toggle"
                  :class="{ 'is-fav': isFavorite(item.key) }"
                  :title="isFavorite(item.key) ? '取消收藏' : '收藏'"
                  @click.stop.prevent="toggleFavorite(item.key)"
                  @pointerdown.stop
                >
                  <StarFilled v-if="isFavorite(item.key)" />
                  <Star v-else />
                </el-icon>

                <span
                  class="drag-handle"
                  title="拖动排序 / 拖到收藏区收藏"
                  @pointerdown.stop="onHandlePointerDown($event, item, item, index, true)"
                  @click.stop.prevent
                >
                  <svg
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="2"
                    stroke-linecap="round"
                  >
                    <path d="M4 6h16M4 12h16M4 18h16" />
                  </svg>
                </span>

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
         悬浮层：收起状态二级菜单 / 拖拽中元素
    ================================================== -->

    <Teleport to="body">

      <!-- 悬浮二级菜单 -->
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

          <div
            v-if="flyout.label"
            class="nav-flyout-title"
          >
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


      <!-- 拖拽跟随影子 -->
      <div
        v-if="dragState"
        class="drag-ghost"
        :style="{
          left: dragGhost.x + 'px',
          top: dragGhost.y + 'px',
          background
        }"
      >

        <el-icon>
          <component :is="iconOf(dragState.icon)" />
        </el-icon>

        <span>
          {{ dragState.label }}
        </span>

      </div>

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
  Close,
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
  Star,
  StarFilled,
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
  Close,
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
  Star,
  StarFilled,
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

const childOrderMap = ref({})

const favoriteKeys = ref([])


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
   收藏
========================================================= */

const leafMap = computed(() => {

  const map = new Map()

  const list = Array.isArray(props.items)
    ? props.items
    : []

  list.forEach(item => {

    if (!item) {

      return

    }

    if (isGroup(item)) {

      visibleChildren(item).forEach(child => {

        if (child && child.path) {

          map.set(child.key, child)

        }

      })

    } else if (item.path) {

      map.set(item.key, item)

    }

  })

  return map

})

const favoriteItems = computed(() => {

  const result = []

  favoriteKeys.value.forEach(key => {

    const node = leafMap.value.get(key)

    if (node) {

      result.push(node)

    }

  })

  return result

})

function isFavorite(key) {

  return favoriteKeys.value.includes(key)

}

function persistFavorites() {

  writeStorage(
    'favorites',
    JSON.stringify(favoriteKeys.value)
  )

}

function addFavorite(key) {

  if (!key || !leafMap.value.has(key) || isFavorite(key)) {

    return

  }

  favoriteKeys.value = [
    ...favoriteKeys.value,
    key
  ]

  persistFavorites()

  updateIndicator()

}

function removeFavorite(key) {

  favoriteKeys.value =
    favoriteKeys.value.filter(item => item !== key)

  persistFavorites()

  updateIndicator()

}

function toggleFavorite(key) {

  if (isFavorite(key)) {

    removeFavorite(key)

  } else {

    addFavorite(key)

  }

}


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

function orderedChildren(item) {

  const list = visibleChildren(item)

  if (!item || !item.key) {

    return list

  }

  const saved = childOrderMap.value[item.key]

  if (!Array.isArray(saved) || !saved.length) {

    return list

  }

  const byKey = new Map(list.map(child => [child.key, child]))

  const result = []

  saved.forEach(key => {

    if (byKey.has(key)) {

      result.push(byKey.get(key))

      byKey.delete(key)

    }

  })

  list.forEach(child => {

    if (byKey.has(child.key)) {

      result.push(child)

      byKey.delete(child.key)

    }

  })

  return result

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

  /*
   * 收藏区里的快捷项优先作为指示器目标；
   * 没有收藏命中时再选普通菜单项。
   */
  const el =
    container.querySelector('.favorites-section .nav-item.is-active')
    || container.querySelector('.nav-item.is-active')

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

    showFlyout(item, event)

    return

  }

  toggleGroup(item)

}


/* =========================================================
   收起状态下的悬浮二级菜单 / 图标提示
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

  }, 180)

}

function closeFlyout() {

  clearFlyoutTimer()

  flyout.visible = false

  flyout.groupKey = null

}

function positionFlyout(item, event, children, showTitle) {

  const el = event?.currentTarget || event?.target

  const estimatedHeight =
    (showTitle ? 40 : 12) + children.length * 44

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

  flyout.label = showTitle ? item.label : ''

  flyout.children = children

  flyout.groupKey = item.key

  flyout.visible = true

}

function showFlyout(item, event) {

  if (!isCollapsed.value) {

    return

  }

  const children = isGroup(item)
    ? visibleChildren(item)
    : [item]

  if (!children.length) {

    return

  }

  clearFlyoutTimer()

  positionFlyout(item, event, children, isGroup(item))

}

function onEntryEnter(event, item) {

  if (!isCollapsed.value) {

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
   指针拖拽：菜单排序 + 拖入收藏
========================================================= */

const dragState = ref(null)

const favoriteDropActive = ref(false)

const dragGhost = reactive({
  x: 0,
  y: 0
})

let pendingDrag = null

let dragOrderChanged = false


function buildDragPayload(
        event,
        node,
        topItem,
        topIndex,
        isTopLevel,
        source = 'sidebar'
) {

  const resolvedSource =
    source === 'sidebar' && !isTopLevel
      ? 'sub'
      : source

  return {

    key: node.key,

    node,

    icon: node.icon,

    label: node.label,

    topItem,

    topIndex,

    parentKey: isTopLevel ? null : topItem.key,

    source: resolvedSource,

    isTopLevel,

    canReorder: isTopLevel === true || resolvedSource === 'sub',

    canFavorite: resolvedSource !== 'favorites' && !isGroup(node),

    startX: event.clientX,

    startY: event.clientY,

    active: false

  }

}

function capturePointer(event) {

  try {

    if (
      event.currentTarget &&
      typeof event.currentTarget.setPointerCapture === 'function' &&
      event.pointerId !== undefined
    ) {

      event.currentTarget.setPointerCapture(event.pointerId)

    }

  } catch (error) {

    // 部分环境不支持指针捕获，忽略

  }

}

function onItemPointerDown(
        event,
        node,
        topItem,
        topIndex,
        isTopLevel
) {

  if (isCollapsed.value) {

    return

  }

  /*
   * 触屏下整项拖动容易和滚动冲突，
   * 触屏统一通过右侧拖拽手柄操作。
   */
  if (event.pointerType !== 'mouse') {

    return

  }

  if (event.button !== undefined && event.button !== 0) {

    return

  }

  capturePointer(event)

  beginDragWatch(
    event,
    buildDragPayload(
      event,
      node,
      topItem,
      topIndex,
      isTopLevel
    ),
    false
  )

}

function onHandlePointerDown(
        event,
        node,
        topItem,
        topIndex,
        isTopLevel
) {

  if (isCollapsed.value) {

    return

  }

  if (event.pointerType === 'mouse'
    && event.button !== undefined
    && event.button !== 0) {

    return

  }

  event.preventDefault()

  capturePointer(event)

  beginDragWatch(
    event,
    buildDragPayload(
      event,
      node,
      topItem,
      topIndex,
      isTopLevel
    ),
    true
  )

}

function onFavoriteItemPointerDown(
        event,
        fav,
        favIndex
) {

  if (isCollapsed.value) {

    return

  }

  if (event.pointerType !== 'mouse') {

    return

  }

  if (event.button !== undefined && event.button !== 0) {

    return

  }

  capturePointer(event)

  beginDragWatch(
    event,
    buildDragPayload(
      event,
      fav,
      fav,
      favIndex,
      true,
      'favorites'
    ),
    false
  )

}

function onFavoriteHandlePointerDown(
        event,
        fav,
        favIndex
) {

  if (isCollapsed.value) {

    return

  }

  if (event.pointerType === 'mouse'
    && event.button !== undefined
    && event.button !== 0) {

    return

  }

  event.preventDefault()

  capturePointer(event)

  beginDragWatch(
    event,
    buildDragPayload(
      event,
      fav,
      fav,
      favIndex,
      true,
      'favorites'
    ),
    true
  )

}

function activateDrag(drag, clientX, clientY) {

  drag.active = true

  dragState.value = drag

  dragGhost.x = clientX

  dragGhost.y = clientY

  closeFlyout()

  document.body.classList.add('sidebar-item-dragging')

}

function beginDragWatch(event, payload, immediate) {

  cleanupDrag()

  pendingDrag = payload

  dragOrderChanged = false

  if (immediate) {

    /*
     * 从拖拽手柄按下时立即进入拖拽态，
     * 不依赖是否产生足够的位移。
     */
    activateDrag(
      payload,
      event.clientX,
      event.clientY
    )

  }

  window.addEventListener('pointermove', onDragPointerMove)

  window.addEventListener('pointerup', onDragPointerUp)

  window.addEventListener('pointercancel', onDragPointerCancel)

}

function onDragPointerMove(event) {

  const drag = pendingDrag

  if (!drag) {

    return

  }

  if (!drag.active) {

    const dx = event.clientX - drag.startX

    const dy = event.clientY - drag.startY

    if (Math.sqrt(dx * dx + dy * dy) < 5) {

      return

    }

    activateDrag(
      drag,
      event.clientX,
      event.clientY
    )

  }

  event.preventDefault()

  dragGhost.x = event.clientX

  dragGhost.y = event.clientY

  updateDragTarget(event.clientX, event.clientY)

}

function updateDragTarget(clientX, clientY) {

  const drag = dragState.value

  if (!drag) {

    return

  }

  const el = document.elementFromPoint(clientX, clientY)

  const favoritesEl =
    el && drag.canFavorite
      ? el.closest('[data-favorites-drop]')
      : null

  favoriteDropActive.value = Boolean(favoritesEl)

  if (favoritesEl) {

    return

  }

  if (!drag.canReorder) {

    return

  }

  /*
   * 收藏区内部拖拽排序
   */
  if (drag.source === 'favorites') {

    const favEntryEl =
      el ? el.closest('.favorite-entry') : null

    if (!favEntryEl) {

      return

    }

    const targetKey =
      favEntryEl.getAttribute('data-fav-key')

    if (!targetKey || targetKey === drag.key) {

      return
    }

    const keys =
      favoriteItems.value.map(item => item.key)

    const fromIndex = keys.indexOf(drag.key)

    const toIndex = keys.indexOf(targetKey)

    if (
      fromIndex < 0 ||
      toIndex < 0 ||
      fromIndex === toIndex
    ) {

      return

    }

    const [movedKey] = keys.splice(fromIndex, 1)

    keys.splice(toIndex, 0, movedKey)

    const hiddenKeys =
      favoriteKeys.value.filter(key => !keys.includes(key))

    favoriteKeys.value = [...keys, ...hiddenKeys]

    dragOrderChanged = true

    updateIndicator()

    return

  }

  /*
   * 分组内子菜单拖拽排序
   */
  if (drag.source === 'sub') {

    const childEl =
      el ? el.closest('.nav-sub-item[data-child-key]') : null

    if (!childEl) {

      return

    }

    const parentKey =
      childEl.getAttribute('data-parent-key')

    if (parentKey !== drag.parentKey) {

      return

    }

    const targetKey =
      childEl.getAttribute('data-child-key')

    if (!targetKey || targetKey === drag.key) {

      return

    }

    const parent =
      orderedItems.value.find(item => item.key === parentKey)

    if (!parent) {

      return

    }

    const keys =
      orderedChildren(parent).map(child => child.key)

    const fromIndex = keys.indexOf(drag.key)

    const toIndex = keys.indexOf(targetKey)

    if (
      fromIndex < 0 ||
      toIndex < 0 ||
      fromIndex === toIndex
    ) {

      return

    }

    const [movedKey] = keys.splice(fromIndex, 1)

    keys.splice(toIndex, 0, movedKey)

    childOrderMap.value = {
      ...childOrderMap.value,
      [parentKey]: keys
    }

    dragOrderChanged = true

    updateIndicator()

    return

  }

  const entryEl =
    el ? el.closest('.nav-entry') : null

  if (!entryEl) {

    return

  }

  const targetKey =
    entryEl.getAttribute('data-entry-key')

  if (!targetKey || targetKey === drag.key) {

    return

  }

  const fromIndex =
    orderedItems.value.findIndex(item => item.key === drag.key)

  const toIndex =
    orderedItems.value.findIndex(item => item.key === targetKey)

  if (
    fromIndex < 0 ||
    toIndex < 0 ||
    fromIndex === toIndex
  ) {

    return

  }

  const keys =
    orderedItems.value.map(item => item.key)

  const [movedKey] = keys.splice(fromIndex, 1)

  keys.splice(toIndex, 0, movedKey)

  customOrder.value = keys

  dragOrderChanged = true

  updateIndicator()

}

function onDragPointerUp() {

  const drag = pendingDrag

  const wasActive = Boolean(drag && drag.active)

  if (wasActive) {

    /*
     * 拖拽结束后拦截一次紧随其后的 click，
     * 避免误触发菜单跳转 / 分组展开。
     */
    const blocker = (event) => {

      event.stopPropagation()

      event.preventDefault()

      window.removeEventListener('click', blocker, true)

    }

    window.addEventListener('click', blocker, true)

    setTimeout(() => {

      window.removeEventListener('click', blocker, true)

    }, 200)


    if (drag.source === 'favorites') {

      if (dragOrderChanged) {

        persistFavorites()

      }

    } else {

      if (favoriteDropActive.value && drag.canFavorite) {

        addFavorite(drag.key)

      }

      if (dragOrderChanged) {

        if (drag.source === 'sub') {

          writeStorage(
            'childOrder',
            JSON.stringify(childOrderMap.value)
          )

        } else if (customOrder.value.length) {

          writeStorage(
            'order',
            JSON.stringify(customOrder.value)
          )

        }

      }

    }

  }

  cleanupDrag()

  updateIndicator()

}

function onDragPointerCancel() {

  cleanupDrag()

  updateIndicator()

}

function cleanupDrag() {

  window.removeEventListener('pointermove', onDragPointerMove)

  window.removeEventListener('pointerup', onDragPointerUp)

  window.removeEventListener('pointercancel', onDragPointerCancel)

  document.body.classList.remove('sidebar-item-dragging')

  pendingDrag = null

  dragState.value = null

  favoriteDropActive.value = false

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
   * 恢复本地偏好：折叠状态 / 宽度 / 排序 / 收藏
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

  try {

    const raw = readStorage('childOrder', '')

    if (raw) {

      const parsed = JSON.parse(raw)

      if (
        parsed &&
        typeof parsed === 'object' &&
        !Array.isArray(parsed)
      ) {

        const map = {}

        Object.keys(parsed).forEach(key => {

          if (Array.isArray(parsed[key])) {

            map[key] = parsed[key].filter(
              itemKey => typeof itemKey === 'string'
            )

          }

        })

        childOrderMap.value = map

      }

    }

  } catch (error) {

    childOrderMap.value = {}

  }

  try {

    const raw = readStorage('favorites', '')

    if (raw) {

      const parsed = JSON.parse(raw)

      if (Array.isArray(parsed)) {

        favoriteKeys.value =
          parsed.filter(key => typeof key === 'string')

      }

    }

  } catch (error) {

    favoriteKeys.value = []

  }

  syncActiveGroup()

  updateIndicator()


  /*
   * 菜单高度变化（展开 / 收起分组、增删收藏）时刷新指示器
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

  cleanupDrag()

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
  will-change: width;
}

.sidebar-nav.resizing {
  transition: none;
}

:global(body.sidebar-resizing) {
  cursor: col-resize;
  user-select: none;
}

:global(body.sidebar-item-dragging) {
  cursor: grabbing;
  user-select: none;
}


/* =========================================================
   Logo
========================================================= */

.sidebar-logo {
  position: relative;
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
  max-width: 170px;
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
  overflow: hidden;
  text-overflow: ellipsis;
}

.logo-subtitle {
  margin-top: 3px;
  font-size: 12px;
  color: #aeb8c4;
}

.collapse-icon-btn {
  position: absolute;
  right: 10px;
  top: 50%;
  transform: translateY(-50%);
  width: 28px;
  height: 28px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 8px;
  background: rgba(255, 255, 255, .08);
  color: #c6d1de;
  font-size: 15px;
  cursor: pointer;
  transition: background .18s ease, color .18s ease;
}

.collapse-icon-btn:hover {
  background: rgba(255, 255, 255, .18);
  color: #fff;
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
   收藏区
========================================================= */

.favorites-section {
  margin: 0 8px 10px;
  padding: 8px;
  border-radius: 12px;
  background: rgba(255, 255, 255, .04);
  border: 1px dashed rgba(255, 255, 255, .16);
  transition:
    border-color .2s ease,
    background .2s ease,
    box-shadow .2s ease;
}

.favorites-section.drop-active {
  border-color: #409eff;
  background: rgba(64, 158, 255, .18);
  box-shadow: 0 0 0 2px rgba(64, 158, 255, .22) inset;
}

.favorites-header {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 2px 4px 6px;
  font-size: 12px;
  letter-spacing: .5px;
  color: #9fb0c4;
}

.favorites-icon {
  color: #f7ba2a;
  font-size: 14px;
}

.favorites-count {
  margin-left: auto;
  padding: 0 7px;
  border-radius: 999px;
  background: rgba(255, 255, 255, .1);
  font-size: 11px;
  line-height: 18px;
  color: #c6d1de;
}

.favorites-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.favorites-empty {
  padding: 10px 6px;
  border: 1px dashed rgba(255, 255, 255, .12);
  border-radius: 8px;
  text-align: center;
  font-size: 12px;
  color: #7e8da0;
}

.favorite-entry {
  position: relative;
}

.favorites-section .nav-item {
  width: 100%;
  height: 40px;
  margin: 0;
  padding: 0 10px;
  font-size: 14px;
}

.favorite-entry .drag-handle {
  opacity: .55;
}

.favorite-entry:hover .drag-handle {
  opacity: 1;
}

.fav-remove {
  flex: 0 0 auto;
  font-size: 13px;
  color: #9fb0c4;
  opacity: 0;
  cursor: pointer;
  transition: opacity .15s ease, color .15s ease;
}

.nav-fav-item:hover .fav-remove {
  opacity: 1;
}

.fav-remove:hover {
  color: #f56c6c;
}

.sidebar-nav.collapsed .favorites-section {
  display: none;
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
  opacity: .35;
}

.nav-item {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 10px;
  width: calc(100% - 16px);
  height: 48px;
  margin: 3px 8px;
  padding: 0 12px;
  box-sizing: border-box;
  border: none;
  border-radius: 10px;
  background: transparent;
  color: #bfcbd9;
  font-size: 15px;
  text-align: left;
  cursor: pointer;
  touch-action: manipulation;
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
   星标收藏按钮 / 拖拽手柄
========================================================= */

.fav-toggle {
  flex: 0 0 auto;
  font-size: 14px;
  color: rgba(255, 255, 255, .35);
  opacity: 0;
  cursor: pointer;
  transition: opacity .15s ease, color .15s ease;
}

.nav-entry:hover .fav-toggle,
.fav-toggle.is-fav {
  opacity: 1;
}

.fav-toggle.is-fav {
  color: #f7ba2a;
}

.fav-toggle:hover {
  color: #f7ba2a;
}

.drag-handle {
  flex: 0 0 auto;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  font-size: 14px;
  color: rgba(255, 255, 255, .45);
  opacity: .5;
  cursor: grab;
  touch-action: none;
  transition: opacity .18s ease, color .18s ease;
}

.drag-handle svg {
  display: block;
  width: 14px;
  height: 14px;
}

.nav-entry:hover .drag-handle,
.favorite-entry:hover .drag-handle {
  opacity: 1;
}

.drag-handle:hover {
  color: rgba(255, 255, 255, .9);
}

.nav-entry:active .drag-handle,
.favorite-entry:active .drag-handle {
  cursor: grabbing;
}

.nav-drag-move {
  transition: transform .22s cubic-bezier(.4, 0, .2, 1);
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
.sidebar-nav.collapsed .drag-handle,
.sidebar-nav.collapsed .fav-toggle {
  display: none;
}

.sidebar-nav.collapsed .nav-children {
  display: none;
}


/* =========================================================
   分组箭头 / 子项展开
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
  padding-left: 30px;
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
   拖拽影子
========================================================= */

.drag-ghost {
  position: fixed;
  z-index: 5000;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border-radius: 8px;
  color: #fff;
  font-size: 13px;
  box-shadow: 0 12px 28px rgba(0, 0, 0, .35);
  pointer-events: none;
  transform: translate(14px, 14px);
  white-space: nowrap;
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
