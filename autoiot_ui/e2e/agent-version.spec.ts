import { test, expect } from '@playwright/test'

test('管理员维护版本、多选类型、清空备注并删除', async ({ page, baseURL }) => {
  const id = '9007199254740993'
  let records: any[] = []
  await page.addInitScript(() => localStorage.setItem('autoiot_token', 'isolated-test'))
  await page.route('**/*', async route => {
    const req = route.request()
    if (!['xhr', 'fetch'].includes(req.resourceType())) return route.continue()
    const url = new URL(req.url())
    if (url.origin !== baseURL) return route.abort()
    const reply = (data: unknown) => route.fulfill({ json: { code: 200, message: 'OK', data } })
    if (url.pathname === '/auth/info') return reply({ userId: '1', userName: '测试管理员', isAdmin: true })
    if (url.pathname === '/project/options') return reply([])
    if (url.pathname === '/project/device-type/options') return reply([{ id, deviceTypeName: 'Linux' }, { id: '2', deviceTypeName: 'Windows' }])
    if (url.pathname === '/project/agent-version/page') return reply({ records, total: records.length, current: 1, size: 10 })
    if (url.pathname.startsWith('/project/agent-version')) {
      if (req.method() === 'DELETE') records = []
      else {
        const body = req.postDataJSON()
        expect(body.deviceTypeIds).toContain(id)
        records = [{ id: '10', ...body, deviceTypeNames: ['Linux', 'Windows'] }]
      }
      return reply(null)
    }
    throw new Error('Unexpected API ' + req.method() + ' ' + url.pathname)
  })
  await page.goto('/agent-version')
  await expect(page.getByText('暂无数据', { exact: true })).toBeVisible()
  await page.getByRole('button', { name: '新增版本' }).click()
  await page.getByLabel('版本号', { exact: true }).fill('1.0.0')
  await page.getByLabel('安装包地址').fill('https://example.com/agent.jar')
  await page.getByLabel('备注', { exact: true }).fill('测试备注')
  await page.locator('.el-dialog .el-select__wrapper').click()
  await page.getByRole('option', { name: 'Linux', exact: true }).click()
  await page.getByRole('option', { name: 'Windows', exact: true }).click()
  await page.getByLabel('版本号', { exact: true }).click()
  await page.getByRole('button', { name: '保存', exact: true }).click()
  await expect(page.getByRole('cell', { name: '1.0.0', exact: true })).toBeVisible()
  await page.getByRole('button', { name: '编辑', exact: true }).click()
  await page.getByLabel('备注', { exact: true }).fill('')
  await page.getByRole('button', { name: '保存', exact: true }).click()
  await expect.poll(() => records[0]?.remark).toBe('')
  await expect(page.getByRole('dialog')).toHaveCount(0)
  await page.getByRole('button', { name: '删除', exact: true }).click()
  await page.getByRole('button', { name: '确定', exact: true }).click()
  await expect(page.getByText('暂无数据', { exact: true })).toBeVisible()
})

test('普通用户不能进入版本管理', async ({ page }) => {
  await page.addInitScript(() => localStorage.setItem('autoiot_token', 'isolated-reader'))
  await page.route('**/auth/info', route => route.fulfill({ json: { code: 200, data: { userId: '2', userName: '普通用户', isAdmin: false } } }))
  await page.route('**/project/options', route => route.fulfill({ json: { code: 200, data: [] } }))
  await page.goto('/agent-version')
  await expect(page).toHaveURL(/403$/)
  await expect(page.getByRole('menuitem', { name: '设备版本' })).toHaveCount(0)
})
