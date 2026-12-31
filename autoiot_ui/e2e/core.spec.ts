import { test as base, expect } from '@playwright/test'
import { randomUUID } from 'node:crypto'

const roles = { admin: 0, leader: 1, editor: 2, reader: 3 }
type Account = keyof typeof roles
const id = '9007199254740993'
const sn = 'SN12345678901234'

const test = base.extend<{ login: (name: Account, wrong?: boolean) => Promise<void> }>({
  login: async ({ page, baseURL }, use) => {
    const password = randomUUID()
    const token = randomUUID()
    let account: Account | undefined
    let bound = true
    const errors: string[] = []
    page.on('pageerror', error => errors.push(error.message))
    await page.route('**/*', async route => {
      const req = route.request()
      const url = new URL(req.url())
      if (url.origin !== baseURL) return route.abort()
      if (!['xhr', 'fetch'].includes(req.resourceType())) return route.continue()
      const reply = (data: unknown, code = 200, message = 'OK') =>
        route.fulfill({ json: { code, message, data } })
      const key = req.method() + ' ' + url.pathname
      const info = () => ({ userId: '42', userName: account, isAdmin: account === 'admin' })
      if (key === 'POST /auth/login') {
        const body = req.postDataJSON()
        if (!Object.hasOwn(roles, body.userName) || body.password !== password)
          return reply(null, 400, '用户名或密码错误')
        account = body.userName
        return reply({ ...info(), token })
      }
      if (!account || req.headers().authorization !== 'Bearer ' + token) {
        errors.push('缺少有效会话 ' + key)
        return reply(null, 401)
      }
      const project = { id, projectName: '回归测试项目', projectRole: roles[account],
        projectUserName: 'leader', projectUserId: '42', projectStatus: 1 }
      const list = (records: unknown[]) => ({ records, total: records.length, current: 1, size: 10 })
      switch (key) {
        case 'GET /auth/info': return reply(info())
        case 'POST /auth/logout':
          account = undefined
          return reply(null)
        case 'GET /project/options': return reply([project])
        case 'GET /project/page': return reply(list([project]))
        case 'GET /system/user/stats': return reply(4)
        case 'GET /system/user/page': return reply(list([{ id: '42', userName: 'leader', createdTime: '2026-12-13 16:48:34' }]))
        case 'GET /project/stats': return reply({ projectCount: 1, deviceCount: 1, onlineCount: 1 })
        case 'GET /system/user/options':
        case 'GET /project/device-type/options':
        case 'GET /system/dict/items': return reply([])
        case 'GET /project/device/51': return reply({ id: '51', deviceSn: sn, onlineStatus: 1, deviceProjectId: id })
        case 'GET /project/device/51/bandwidth': {
          const day = url.searchParams.get('date')
          return reply([{ collectTime: day + ' 09:00:00', uploadSpeed: 20 }, { collectTime: day + ' 09:05:00', uploadSpeed: 40 }])
        }
        case 'GET /project/device/page':
          if (account !== 'admin') expect(url.searchParams.get('projectId')).toBe(id)
          return reply(list(bound ? (account === 'admin' ? [1, 0, null] : [1]).map((onlineStatus, index) => ({
            agentVersion: index === 0 ? '1.0.0' : undefined,
            id: String(51 + index), deviceSn: index ? sn.slice(0, -1) + index : sn,
            deviceProjectId: id, deviceStatus: 1, deviceStatusName: '正常', onlineStatus,
            createdTime: '2026-12-13 16:48:34'
          })) : []))
        case 'PUT /project/device/51/unbind':
          if (account !== 'leader' && account !== 'admin') return reply(null, 403)
          bound = false
          return reply(null)
        default:
          errors.push(key)
          return reply(null, 500)
      }
    })
    await use(async (name, wrong = false) => {
      await page.goto('/login')
      await page.getByPlaceholder('请输入登录名').fill(name)
      await page.getByPlaceholder('请输入密码').fill(wrong ? 'Invalid123!' : password)
      await page.getByRole('button', { name: '进入工作台' }).click()
      if (!wrong) await expect(page).toHaveURL(name === 'admin' ? /\/home$/ : /\/project$/)
    })
    expect(errors).toEqual([])
  }
})

test('设备在线状态与生命周期分开显示', async ({ page, login }) => {
  await login('admin')
  await page.goto('/device')
  await expect(page.getByRole('columnheader', { name: '在线状态' })).toBeVisible()
  const rows = page.locator('.el-table__body tr')
  const statusColumn = (await page.getByRole('columnheader').allTextContents()).findIndex(text => text.trim() === '在线状态')
  await expect(rows.first()).toContainText('1.0.0')
  for (const [i, state] of ['在线', '离线', '未知'].entries()) {
    await expect(rows.nth(i)).toContainText('正常')
    await expect(rows.nth(i).locator('td').nth(statusColumn)).toHaveText(state)
  }
})

for (const path of ['/device', '/project', '/user']) {
  test(path + ' 横向滚动时固定操作列遮住底层文字', async ({ page, login }) => {
    await login('admin')
    await page.setViewportSize({ width: 760, height: 800 })
    await page.goto(path)
    const table = page.locator('.data-table')
    const cell = table.locator('td.el-table-fixed-column--right').first()
    await expect(cell).toBeVisible()
    const wrap = table.locator('.el-table__body-wrapper .el-scrollbar__wrap').first()
    await expect.poll(() => wrap.evaluate(el => {
      el.scrollLeft = (el.scrollWidth - el.clientWidth) / 2
      return el.scrollLeft
    })).toBeGreaterThan(0)
    const opaque = /^(rgb\(|#[0-9a-f]{6}$)/
    await expect(table.locator('th.el-table-fixed-column--right').first()).toHaveCSS('background-color', opaque)
    await expect(cell).toHaveCSS('background-color', opaque)
    await cell.hover()
    await expect(cell).toHaveCSS('background-color', opaque)
  })
}

test('匿名访问和错误密码不能进入后台', async ({ page, login }) => {
  await page.goto('/user')
  await expect(page).toHaveURL(/login\?redirect=/)
  await login('reader', true)
  await expect(page.getByText('用户名或密码错误')).toBeVisible()
  await expect(page).toHaveURL(/\/login$/)
})

test('管理员刷新后保留权限，退出后受保护路由要求重新登录', async ({ page, login }) => {
  await login('admin')
  await page.waitForLoadState('networkidle')
  await page.goto('/project')
  await expect(page.getByRole('button', { name: '新增项目' })).toBeVisible()
  await expect(page.getByRole('button', { name: '删除' })).toBeVisible()
  await page.locator('.profile-trigger').click()
  const logout = page.waitForResponse('**/auth/logout')
  await page.getByText('退出登录').click()
  expect((await logout).ok()).toBeTruthy()
  await expect(page).toHaveURL(/\/login/)
  await page.goto('/project')
  await expect(page).toHaveURL(/login\?redirect=/)
})

for (const name of ['leader', 'editor', 'reader'] as const) {
  test(name + ' 项目和设备操作权限', async ({ page, login }) => {
    await login(name)
    const button = (name: string) => page.getByRole('button', { name, exact: true })
    await expect(button('项目设备')).toBeVisible()
    await expect(button('编辑')).toHaveCount(name === 'leader' ? 1 : 0)
    await expect(button('删除')).toHaveCount(0)
    await button('项目设备').click()
    await expect(page).toHaveURL('/project-device/' + id)
    await expect(page.getByText(sn, { exact: true })).toBeVisible()
    if (name === 'leader') {
      await button('解绑').click()
      await page.locator('.el-message-box__btns .el-button--primary').click()
      await expect(page.getByText('设备已解绑')).toBeVisible()
      await expect(page.getByText(sn, { exact: true })).toHaveCount(0)
    } else {
      await expect(button('解绑')).toHaveCount(0)
      await expect(button('绑定设备')).toHaveCount(0)
    }
    await page.goto('/user')
    await expect(page).toHaveURL(/\/403$/)
  })
}

test('设备详情默认单日带宽并支持七日选择、空数据及失败重试', async ({ page, login }) => {
  await login('admin')
  await page.goto('/device')
  await page.getByRole('button', { name: '详情', exact: true }).first().click()
  await expect(page.getByRole('img', { name: '设备单日上传带宽折线图' })).toBeVisible()
  await expect(page.locator('circle')).toHaveCount(2)
  await page.locator('.el-select__wrapper').click()
  await expect(page.getByRole('option')).toHaveCount(7)
  await page.getByRole('option').nth(6).click()
  await expect(page.getByRole('img', { name: '设备单日上传带宽折线图' })).toBeVisible()
  await page.route('**/project/device/51/bandwidth?*', route => route.fulfill({ json: { code: 200, data: [] } }))
  await page.getByRole('button', { name: '刷新', exact: true }).click()
  await expect(page.getByText('该日期暂无带宽记录')).toBeVisible()
  await page.route('**/project/device/51/bandwidth?*', route => route.fulfill({ status: 500, json: { code: 500, message: '查询失败' } }))
  await page.getByRole('button', { name: '刷新', exact: true }).click()
  await expect(page.getByText('设备详情加载失败')).toBeVisible()
  await expect(page.getByRole('button', { name: '重试', exact: true })).toBeVisible()
})
