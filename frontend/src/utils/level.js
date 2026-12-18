const LEVEL_THRESHOLDS = [
  { min: 0, max: 29, level: 1, title: '新手上路' },
  { min: 30, max: 99, level: 2, title: '渐入佳境' },
  { min: 100, max: 199, level: 3, title: '初学乍练' },
  { min: 200, max: 499, level: 4, title: '活跃分子' },
  { min: 500, max: 999, level: 5, title: '社区核心' },
  { min: 1000, max: Infinity, level: 6, title: '传说元老' }
]

/**
 * 计算用户等级和头衔
 * @param {number} points 用户当前积分
 * @returns {object} 包含 level 和 title 的对象
 */
export function getUserLevelInfo(points) {
  const p = points || 0
  const info = LEVEL_THRESHOLDS.find(t => p >= t.min && p <= t.max) || LEVEL_THRESHOLDS[0]
  return { level: info.level, title: info.title }
}

/**
 * 计算用户升级进度
 * @param {number} points 当前积分
 * @returns {object} 进度信息
 */
export function getLevelProgress(points) {
  const p = points || 0
  const current = LEVEL_THRESHOLDS.find(t => p >= t.min && p <= t.max) || LEVEL_THRESHOLDS[0]
  
  if (current.level === 6) {
    return {
      currentLevel: 6,
      nextLevel: 6,
      currentPoints: p,
      nextPoints: p,
      percent: 100,
      isMax: true
    }
  }

  const next = LEVEL_THRESHOLDS.find(t => t.level === current.level + 1)
  const levelPoints = p - current.min
  const requiredPoints = next.min - current.min
  const percent = Math.min(100, Math.max(0, (levelPoints / requiredPoints) * 100))

  return {
    currentLevel: current.level,
    nextLevel: next.level,
    currentPoints: p,
    nextPoints: next.min,
    percent: percent.toFixed(1),
    isMax: false
  }
}
