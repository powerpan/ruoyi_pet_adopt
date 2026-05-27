/*
 * Business-loop demo recorder for the pet adoption project.
 * Output: outputs/demo/pet-adopt-business-loop-demo.webm and .mp4
 */
const fs = require('fs')
const path = require('path')
const childProcess = require('child_process')
const { chromium } = require('@playwright/test')

const ROOT = path.resolve(__dirname, '..')
const API_BASE = process.env.DEMO_API_BASE || 'http://localhost:8080'
const APP_BASE = process.env.DEMO_APP_BASE || 'http://localhost:8088'
const DB_HOST = process.env.DEMO_DB_HOST || '127.0.0.1'
const DB_PORT = process.env.DEMO_DB_PORT || '3306'
const DB_USER = process.env.DEMO_DB_USER || 'root'
const DB_PASSWORD = process.env.DEMO_DB_PASSWORD || 'root'
const DB_NAME = process.env.DEMO_DB_NAME || 'ruoyi_pet_adopt'
const ADMIN_USERNAME = process.env.DEMO_ADMIN_USERNAME || 'admin'
const ADMIN_PASSWORD = process.env.DEMO_ADMIN_PASSWORD || 'admin123'
const A_USERNAME = process.env.DEMO_A_USERNAME || 'demo_a'
const B_USERNAME = process.env.DEMO_B_USERNAME || 'demo_b'
const DEMO_PASSWORD = process.env.DEMO_PASSWORD || ADMIN_PASSWORD
const A_USER_ID = Number(process.env.DEMO_A_USER_ID || 9001)
const B_USER_ID = Number(process.env.DEMO_B_USER_ID || 9002)
const PET_NAME = process.env.DEMO_PET_NAME || '演示小橘'
const OUT_DIR = path.join(ROOT, 'outputs', 'demo')
const VIDEO_TMP_DIR = path.join(OUT_DIR, '.recording')
const WEBM_OUT = path.join(OUT_DIR, 'pet-adopt-business-loop-demo.webm')
const MP4_OUT = path.join(OUT_DIR, 'pet-adopt-business-loop-demo.mp4')
const PREVIEW_OUT = path.join(OUT_DIR, 'pet-adopt-business-loop-demo-preview.png')

function mysqlArgs() {
  return [
    '--protocol=tcp',
    '-h', DB_HOST,
    '-P', DB_PORT,
    '-u' + DB_USER,
    '-p' + DB_PASSWORD,
    '--default-character-set=utf8mb4',
    DB_NAME
  ]
}

function runSql(sql) {
  childProcess.execFileSync('mysql', mysqlArgs(), { input: sql, stdio: ['pipe', 'pipe', 'pipe'] })
}

function ensureCleanOutput() {
  fs.rmSync(VIDEO_TMP_DIR, { recursive: true, force: true })
  fs.mkdirSync(VIDEO_TMP_DIR, { recursive: true })
  fs.mkdirSync(OUT_DIR, { recursive: true })
  for (const file of [WEBM_OUT, MP4_OUT, PREVIEW_OUT]) {
    fs.rmSync(file, { force: true })
  }
}

function setupDemoData() {
  runSql(`
SET @admin_password := (SELECT password FROM sys_user WHERE user_name = '${ADMIN_USERNAME}' LIMIT 1);

DROP TEMPORARY TABLE IF EXISTS demo_pet_ids;
CREATE TEMPORARY TABLE demo_pet_ids (id BIGINT PRIMARY KEY);
INSERT IGNORE INTO demo_pet_ids
SELECT id FROM pet_adoption_pet
WHERE publisher_user_id IN (${A_USER_ID}, ${B_USER_ID})
   OR adopted_user_id IN (${A_USER_ID}, ${B_USER_ID})
   OR name LIKE '演示小橘%';

DROP TEMPORARY TABLE IF EXISTS demo_application_ids;
CREATE TEMPORARY TABLE demo_application_ids (id BIGINT PRIMARY KEY);
INSERT IGNORE INTO demo_application_ids
SELECT id FROM pet_adoption_application
WHERE adoption_pet_id IN (SELECT id FROM demo_pet_ids)
   OR applicant_user_id IN (${A_USER_ID}, ${B_USER_ID})
   OR publisher_user_id IN (${A_USER_ID}, ${B_USER_ID});

DELETE FROM pet_notification
WHERE receiver_user_id IN (${A_USER_ID}, ${B_USER_ID})
   OR actor_user_id IN (${A_USER_ID}, ${B_USER_ID})
   OR (target_type = 'adoption_pet' AND target_id IN (SELECT id FROM demo_pet_ids))
   OR (target_type = 'adoption_application' AND target_id IN (SELECT id FROM demo_application_ids));
DELETE FROM pet_adoption_message
WHERE adoption_pet_id IN (SELECT id FROM demo_pet_ids)
   OR application_id IN (SELECT id FROM demo_application_ids);
DELETE FROM pet_adoption_application
WHERE id IN (SELECT id FROM demo_application_ids)
   OR adoption_pet_id IN (SELECT id FROM demo_pet_ids);
DELETE FROM pet_audit_record
WHERE target_type = 'adoption_pet'
  AND target_id IN (SELECT id FROM demo_pet_ids);
DELETE FROM pet_profile
WHERE user_id IN (${A_USER_ID}, ${B_USER_ID})
  AND name LIKE '演示小橘%';
DELETE FROM pet_adoption_pet
WHERE id IN (SELECT id FROM demo_pet_ids)
   OR publisher_user_id IN (${A_USER_ID}, ${B_USER_ID})
   OR adopted_user_id IN (${A_USER_ID}, ${B_USER_ID});

INSERT INTO sys_user (
  user_id, dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar,
  password, status, del_flag, login_ip, login_date, create_by, create_time, update_by, update_time, remark
) VALUES
  (${A_USER_ID}, NULL, '${A_USERNAME}', '发布方A', '00', 'demo_a@example.local', '13800009001', '2', '',
   @admin_password, '0', '0', '', NULL, 'admin', NOW(), 'admin', NOW(), '业务闭环演示账号A'),
  (${B_USER_ID}, NULL, '${B_USERNAME}', '申请人B', '00', 'demo_b@example.local', '13800009002', '2', '',
   @admin_password, '0', '0', '', NULL, 'admin', NOW(), 'admin', NOW(), '业务闭环演示账号B')
ON DUPLICATE KEY UPDATE
  nick_name = VALUES(nick_name),
  email = VALUES(email),
  phonenumber = VALUES(phonenumber),
  password = @admin_password,
  status = '0',
  del_flag = '0',
  update_by = 'admin',
  update_time = NOW(),
  remark = VALUES(remark);

DELETE FROM sys_user_role WHERE user_id IN (${A_USER_ID}, ${B_USER_ID});
INSERT INTO sys_user_role (user_id, role_id) VALUES (${A_USER_ID}, 3), (${B_USER_ID}, 3);

INSERT INTO pet_user_profile (user_id, nickname, avatar, bio, homepage_cover, create_by, create_time, update_by, update_time, remark)
VALUES
  (${A_USER_ID}, '发布方A', '', '演示发布方账号：负责发布待领养宠物、处理申请和确认移交。', '', '${A_USERNAME}', NOW(), '${A_USERNAME}', NOW(), 'demo'),
  (${B_USER_ID}, '申请人B', '', '演示申请人账号：负责在领养大厅提交申请并参与沟通。', '', '${B_USERNAME}', NOW(), '${B_USERNAME}', NOW(), 'demo')
ON DUPLICATE KEY UPDATE
  nickname = VALUES(nickname),
  bio = VALUES(bio),
  update_by = VALUES(update_by),
  update_time = NOW(),
  remark = 'demo';
`)
}

async function login(username, password) {
  const res = await fetch(`${API_BASE}/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password })
  })
  const data = await res.json()
  if (!res.ok || data.code !== 200 || !data.token) {
    throw new Error(`Login failed for ${username}: ${JSON.stringify(data)}`)
  }
  return data.token
}

async function api(token, method, url, data) {
  const res = await fetch(`${API_BASE}${url}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {})
    },
    body: data ? JSON.stringify(data) : undefined
  })
  const payload = await res.json()
  if (!res.ok || Number(payload.code) !== 200) {
    throw new Error(`${method} ${url} failed: ${JSON.stringify(payload)}`)
  }
  return payload
}

async function waitForText(page, text, timeout = 15000) {
  await page.waitForFunction(
    expected => document.body && document.body.innerText.includes(expected),
    text,
    { timeout }
  )
}

async function waitUntilGoneFromText(page, text, timeout = 15000) {
  await page.waitForFunction(
    expected => document.body && !document.body.innerText.includes(expected),
    text,
    { timeout }
  )
}

async function settle(page, text) {
  await page.waitForLoadState('domcontentloaded')
  if (text) {
    await waitForText(page, text)
  }
  await page.waitForTimeout(500)
}

async function clearOverlays(page) {
  await page.evaluate(() => {
    document.querySelectorAll('[data-demo-caption], [data-demo-pointer]').forEach(item => item.remove())
  }).catch(() => {})
}

async function caption(page, title, detail = '', dwell = 1150) {
  await page.evaluate(({ title, detail }) => {
    document.querySelectorAll('[data-demo-caption]').forEach(item => item.remove())
    const box = document.createElement('div')
    box.setAttribute('data-demo-caption', '1')
    box.style.cssText = [
      'position:fixed',
      'left:22px',
      'top:18px',
      'z-index:2147483647',
      'max-width:760px',
      'padding:13px 17px',
      'border-radius:8px',
      'background:rgba(28, 116, 105, .97)',
      'color:#fff',
      'box-shadow:0 14px 34px rgba(0,0,0,.2)',
      'font-family:-apple-system,BlinkMacSystemFont,"Segoe UI","PingFang SC",sans-serif',
      'line-height:1.45',
      'letter-spacing:0'
    ].join(';')
    const h = document.createElement('div')
    h.textContent = title
    h.style.cssText = 'font-size:21px;font-weight:750;margin-bottom:3px;'
    box.appendChild(h)
    if (detail) {
      const p = document.createElement('div')
      p.textContent = detail
      p.style.cssText = 'font-size:14px;opacity:.96;'
      box.appendChild(p)
    }
    document.body.appendChild(box)
  }, { title, detail })
  await page.waitForTimeout(dwell)
}

async function pointAt(page, locator, label) {
  await locator.scrollIntoViewIfNeeded()
  const box = await locator.boundingBox()
  if (!box) {
    throw new Error(`Cannot point at invisible locator: ${label}`)
  }
  await page.evaluate(({ x, y, label }) => {
    document.querySelectorAll('[data-demo-pointer]').forEach(item => item.remove())
    const layer = document.createElement('div')
    layer.setAttribute('data-demo-pointer', '1')
    layer.style.cssText = 'position:fixed;left:0;top:0;z-index:2147483647;pointer-events:none;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI","PingFang SC",sans-serif;'

    const arrow = document.createElement('div')
    arrow.textContent = '➜'
    arrow.style.cssText = [
      'position:fixed',
      `left:${Math.max(10, x - 76)}px`,
      `top:${Math.max(10, y - 34)}px`,
      'color:#ff3b30',
      'font-size:54px',
      'font-weight:900',
      'line-height:1',
      'text-shadow:0 3px 12px rgba(0,0,0,.22)'
    ].join(';')

    const ring = document.createElement('div')
    ring.style.cssText = [
      'position:fixed',
      `left:${x - 17}px`,
      `top:${y - 17}px`,
      'width:34px',
      'height:34px',
      'border:4px solid #ff3b30',
      'border-radius:50%',
      'box-shadow:0 0 0 8px rgba(255,59,48,.16)',
      'background:rgba(255,255,255,.18)'
    ].join(';')

    const tag = document.createElement('div')
    tag.textContent = label
    tag.style.cssText = [
      'position:fixed',
      `left:${Math.min(window.innerWidth - 280, Math.max(10, x + 18))}px`,
      `top:${Math.max(10, y - 18)}px`,
      'max-width:260px',
      'padding:7px 10px',
      'border-radius:8px',
      'background:rgba(255,59,48,.96)',
      'color:white',
      'font-size:14px',
      'font-weight:700',
      'box-shadow:0 8px 22px rgba(0,0,0,.22)'
    ].join(';')

    layer.appendChild(arrow)
    layer.appendChild(ring)
    layer.appendChild(tag)
    document.body.appendChild(layer)
  }, { x: box.x + box.width / 2, y: box.y + box.height / 2, label })
  await page.waitForTimeout(650)
}

async function clickWithPointer(page, locator, label, options = {}) {
  await pointAt(page, locator, label)
  await locator.click({ timeout: 15000, ...options })
  await page.waitForTimeout(450)
}

async function fillWithPointer(page, locator, label, value) {
  await pointAt(page, locator, label)
  await locator.fill(value)
  await page.waitForTimeout(260)
}

function formInput(scope, label, selector = 'input, textarea') {
  return scope.locator('.el-form-item', { hasText: label }).locator(selector).first()
}

async function chooseSelect(page, scope, label, value) {
  await clickWithPointer(page, formInput(scope, label, 'input'), `选择${label}`)
  const option = page.locator('.el-select-dropdown:visible .el-select-dropdown__item', { hasText: value }).last()
  await clickWithPointer(page, option, value)
}

async function switchUser(context, page, token, title, detail = '') {
  await page.goto('about:blank')
  await context.clearCookies()
  await context.addCookies([{ name: 'Admin-Token', value: token, domain: 'localhost', path: '/' }])
  await page.goto(`${APP_BASE}/#/`)
  await settle(page, '宠物领养平台')
  await caption(page, title, detail, 1000)
}

async function openApp(page, route, marker) {
  await clearOverlays(page)
  await page.goto('about:blank')
  await page.goto(`${APP_BASE}/#${route}`)
  await settle(page, marker)
}

async function openManageTab(page, tabName) {
  const labels = { publish: '发布领养', mine: '我的申请', received: '收到的申请' }
  const label = labels[tabName]
  await openApp(page, `/adoption-manage?tab=${tabName}`, '我的领养')
  await clickWithPointer(page, page.getByRole('tab', { name: label, exact: true }), `打开${label}`)
  await waitForText(page, label)
}

async function rowByText(page, text) {
  const row = page.locator('.el-table__body-wrapper tbody tr', { hasText: text }).filter({ visible: true }).first()
  await row.waitFor({ state: 'visible', timeout: 15000 })
  return row
}

function visibleButton(page, name) {
  return page.getByRole('button', { name, exact: true }).filter({ visible: true }).first()
}

async function findDemoPet(tokenA) {
  const list = await api(tokenA, 'GET', '/app/pet/adoptions/mine?pageNum=1&pageSize=100')
  const pet = (list.rows || []).find(item => item.name === PET_NAME)
  if (!pet || !pet.id) {
    throw new Error(`Cannot find demo pet "${PET_NAME}" after publishing`)
  }
  return pet
}

async function findDemoApplication(tokenB, petId) {
  const list = await api(tokenB, 'GET', '/app/pet/adoption-applications/mine?pageNum=1&pageSize=100')
  const application = (list.rows || []).find(item => Number(item.adoptionPetId) === Number(petId))
  if (!application || !application.id) {
    throw new Error(`Cannot find demo application for pet ${petId}`)
  }
  return application
}

function convertToMp4() {
  const candidates = [
    process.env.FFMPEG_PATH,
    '/opt/homebrew/bin/ffmpeg',
    '/Users/ericpan/Library/Caches/ms-playwright/ffmpeg-1011/ffmpeg-mac'
  ].filter(Boolean)
  const ffmpeg = candidates.find(file => fs.existsSync(file))
  if (!ffmpeg) {
    return false
  }
  childProcess.execFileSync(ffmpeg, [
    '-y',
    '-i', WEBM_OUT,
    '-c:v', 'libx264',
    '-pix_fmt', 'yuv420p',
    '-movflags', '+faststart',
    MP4_OUT
  ], { stdio: 'inherit' })
  return true
}

async function main() {
  ensureCleanOutput()
  setupDemoData()
  const adminToken = await login(ADMIN_USERNAME, ADMIN_PASSWORD)
  const tokenA = await login(A_USERNAME, DEMO_PASSWORD)
  const tokenB = await login(B_USERNAME, DEMO_PASSWORD)

  const browser = await chromium.launch({ headless: true })
  const context = await browser.newContext({
    viewport: { width: 1280, height: 720 },
    locale: 'zh-CN',
    recordVideo: {
      dir: VIDEO_TMP_DIR,
      size: { width: 1280, height: 720 }
    }
  })
  const page = await context.newPage()
  page.setDefaultTimeout(15000)

  await switchUser(context, page, tokenA, 'A 账号：发布待领养宠物', '发布方进入“我的领养”，新建一只待领养宠物并提交审核。')
  await openApp(page, '/adoption-manage', '发布待领养宠物')
  await fillWithPointer(page, formInput(page, '名称'), '填写宠物名称', PET_NAME)
  await chooseSelect(page, page, '物种', '猫')
  await fillWithPointer(page, formInput(page, '品种'), '填写品种', '中华田园猫')
  await chooseSelect(page, page, '性别', '公')
  await fillWithPointer(page, formInput(page, '月龄'), '填写月龄', '8')
  await fillWithPointer(page, formInput(page, '城市'), '填写城市', '广州')
  await fillWithPointer(page, formInput(page, '健康'), '填写健康情况', '已完成基础体检和驱虫，精神状态良好')
  await fillWithPointer(page, formInput(page, '性格'), '填写性格特点', '亲人、活泼，适合有稳定居住环境的领养人。')
  await fillWithPointer(page, formInput(page, '要求'), '填写领养要求', '希望领养人接受回访沟通，按时免疫，不笼养不弃养。')
  await clickWithPointer(page, page.getByRole('button', { name: '提交审核' }), '提交审核')
  await waitForText(page, '已提交审核')
  await caption(page, '发布成功：进入待审核', 'A 的发布记录已经生成，平台审核通过后才进入领养大厅。')
  const pet = await findDemoPet(tokenA)

  await api(adminToken, 'POST', '/manager/pet/adoptions/audit', {
    targetId: pet.id,
    auditStatus: 2,
    auditReason: '演示审核通过，已进入领养大厅。'
  })
  await openApp(page, '/adoption-manage', '我的发布')
  await waitForText(page, PET_NAME)
  await waitForText(page, '已发布')
  await caption(page, '平台审核通过', '现在这条待领养信息已经公开，B 可以在“我要领养”中看到并申请。')

  await switchUser(context, page, tokenB, 'B 账号：在领养大厅提交申请', '申请人进入“我要领养”，查看 A 发布的宠物详情并填写领养申请。')
  await openApp(page, '/adoptions', '领养大厅')
  await waitForText(page, PET_NAME)
  const card = page.locator('.adoption-card', { hasText: PET_NAME }).first()
  await clickWithPointer(page, card, '打开宠物详情')
  await settle(page, PET_NAME)
  await clickWithPointer(page, page.getByRole('button', { name: '申请领养' }), '申请领养')
  const applyDialog = page.locator('.el-dialog', { hasText: '提交领养申请' }).last()
  await fillWithPointer(page, formInput(applyDialog, '真实姓名'), '填写真实姓名', '李明')
  await fillWithPointer(page, formInput(applyDialog, '联系电话'), '填写联系电话', '13800000002')
  await fillWithPointer(page, formInput(applyDialog, '所在城市'), '填写城市', '广州')
  await fillWithPointer(page, formInput(applyDialog, '居住情况'), '填写居住情况', '自有住房，家人同意领养')
  await fillWithPointer(page, formInput(applyDialog, '养宠经验'), '填写养宠经验', '曾照顾猫咪两年，了解驱虫、免疫和日常陪伴。')
  await fillWithPointer(page, formInput(applyDialog, '申请理由'), '填写申请理由', '希望领养一只亲人的猫，家庭时间稳定，可以长期照顾。')
  await fillWithPointer(page, formInput(applyDialog, '领养承诺'), '填写领养承诺', '承诺科学喂养、按时免疫、保持沟通，不转送不弃养。')
  await clickWithPointer(page, applyDialog.getByRole('button', { name: '提交申请' }), '提交申请')
  await settle(page, '我的领养')
  await clickWithPointer(page, page.getByRole('tab', { name: '我的申请' }), '查看我的申请')
  await waitForText(page, PET_NAME)
  await caption(page, '申请已提交', 'B 的申请进入“我的申请”，等待 A 在收到的申请中处理。')
  const application = await findDemoApplication(tokenB, pet.id)

  await switchUser(context, page, tokenA, 'A 账号：处理申请并进入沟通', '发布方看到 B 的申请，先把申请推进到沟通状态，再进入聊天确认信息。')
  await openManageTab(page, 'received')
  await rowByText(page, PET_NAME)
  await clickWithPointer(page, visibleButton(page, '进入沟通'), '进入沟通')
  await waitForText(page, '沟通中')
  await rowByText(page, PET_NAME)
  await clickWithPointer(page, visibleButton(page, '查看/沟通'), '查看/沟通')
  const publisherDialog = page.locator('.el-dialog', { hasText: `处理申请 - ${PET_NAME}` }).last()
  await publisherDialog.waitFor({ state: 'visible' })
  await fillWithPointer(page, publisherDialog.locator('.chat-input textarea'), 'A 发送沟通消息', '你好，我是发布方A。小橘目前状态稳定，周六上午可以线下看宠。')
  await clickWithPointer(page, publisherDialog.locator('.chat-input button', { hasText: '发送' }), '发送')
  await waitForText(page, '周六上午可以线下看宠')
  await caption(page, 'A 已发起沟通', '发布方先确认看宠时间和领养条件，消息会同步给申请人。')

  await switchUser(context, page, tokenB, 'B 账号：查看沟通并回复', '申请人在“我的申请”里进入沟通，回复是否接受约看安排。')
  await openManageTab(page, 'mine')
  await rowByText(page, PET_NAME)
  await clickWithPointer(page, visibleButton(page, '沟通'), '进入沟通')
  const applicantDialog = page.locator('.el-dialog', { hasText: `申请沟通 - ${PET_NAME}` }).last()
  await applicantDialog.waitFor({ state: 'visible' })
  await waitForText(page, '周六上午可以线下看宠')
  await fillWithPointer(page, applicantDialog.locator('.chat-input textarea'), 'B 回复沟通消息', '可以，我会按时到现场，并带好身份证明和航空箱。')
  await clickWithPointer(page, applicantDialog.locator('.chat-input button', { hasText: '发送' }), '发送')
  await waitForText(page, '按时到现场')
  await caption(page, 'B 已确认沟通', '双方完成线上沟通后，A 可以安排线下看宠。')

  await switchUser(context, page, tokenA, 'A 账号：安排约看', '发布方把申请从“沟通中”推进到“已约看宠”，填写看宠时间和地点。')
  await openManageTab(page, 'received')
  await rowByText(page, PET_NAME)
  await clickWithPointer(page, visibleButton(page, '约看宠'), '约看宠')
  const scheduleDialog = page.locator('.el-dialog', { hasText: `处理申请 - ${PET_NAME}` }).last()
  await scheduleDialog.waitFor({ state: 'visible' })
  await fillWithPointer(page, formInput(scheduleDialog, '看宠时间'), '填写看宠时间', '2026-05-30 10:00:00')
  await page.keyboard.press('Enter')
  await fillWithPointer(page, formInput(scheduleDialog, '看宠地点'), '填写看宠地点', '广州市天河区宠物领养演示点')
  await fillWithPointer(page, formInput(scheduleDialog, '处理意见'), '填写处理意见', '双方已沟通确认，安排周六上午线下看宠。')
  await clickWithPointer(page, scheduleDialog.getByRole('button', { name: '保存' }), '保存约看')
  await waitForText(page, '已约看宠')
  await caption(page, '约看已安排', '申请状态变为“已约看宠”，宠物在大厅中进入已预约状态。')

  await openManageTab(page, 'received')
  await rowByText(page, PET_NAME)
  await clickWithPointer(page, visibleButton(page, '确认移交'), '确认移交')
  await clickWithPointer(page, page.locator('.el-message-box__btns button', { hasText: '确定' }), '确认')
  await waitForText(page, '已确认领养')
  await caption(page, '线下移交完成', 'A 确认移交后，申请状态变为“已确认领养”，宠物状态变为“已领养”。')

  await switchUser(context, page, tokenB, 'B 账号：查看领养结果', '申请人的“我的申请”同步显示已确认领养，并收到确认结果。')
  await openManageTab(page, 'mine')
  await waitForText(page, PET_NAME)
  await waitForText(page, '已确认领养')
  await caption(page, 'B 已完成领养闭环', '到这里，发布、申请、沟通、约看、移交全部完成。')

  await openApp(page, '/adoptions', '领养大厅')
  await fillWithPointer(page, page.locator('.toolbar input[placeholder="搜索名称、品种或领养要求"]'), '搜索已领养宠物', PET_NAME)
  await clickWithPointer(page, page.getByRole('button', { name: '搜索' }), '搜索')
  await waitForText(page, '暂无符合条件的待领养宠物')
  await waitUntilGoneFromText(page, PET_NAME).catch(() => {})
  const publicList = await api(null, 'GET', `/app/pet/adoptions?keyword=${encodeURIComponent(PET_NAME)}&pageNum=1&pageSize=10`)
  if ((publicList.rows || []).some(item => Number(item.id) === Number(pet.id))) {
    throw new Error('Adopted demo pet is still visible in public adoption hall')
  }
  await caption(page, '闭环验证：已领养不再公开', '搜索不到刚完成移交的宠物，说明“我要领养”只展示仍可推进的领养信息。', 1500)

  await page.screenshot({ path: PREVIEW_OUT, fullPage: false })
  const video = page.video()
  await page.close()
  await context.close()
  await browser.close()

  const rawVideo = await video.path()
  fs.copyFileSync(rawVideo, WEBM_OUT)
  fs.rmSync(VIDEO_TMP_DIR, { recursive: true, force: true })
  const hasMp4 = convertToMp4()
  console.log(`WEBM: ${WEBM_OUT}`)
  console.log(hasMp4 ? `MP4: ${MP4_OUT}` : 'MP4: skipped, ffmpeg not found')
  console.log(`PREVIEW: ${PREVIEW_OUT}`)
}

main().catch(err => {
  console.error(err)
  process.exit(1)
})
