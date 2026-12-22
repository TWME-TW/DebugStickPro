import assert from 'node:assert/strict'
import mineflayer from 'mineflayer'

const port = Number(process.env.DSP_E2E_PORT)
const version = process.env.DSP_MINEFLAYER_VERSION
const username = process.env.DSP_E2E_USERNAME ?? 'DSPTest'
const timeoutMs = 45_000

if (!Number.isInteger(port) || !version) {
  throw new Error('DSP_E2E_PORT and DSP_MINEFLAYER_VERSION are required')
}

const bot = mineflayer.createBot({
  host: '127.0.0.1',
  port,
  username,
  version,
  auth: 'offline'
})

const messages = []
const entityPackets = []
bot.on('messagestr', message => messages.push(message))
bot._client.on('packet', (data, metadata) => {
  if (metadata.name.includes('spawn_entity') || metadata.name === 'entity_metadata' || metadata.name === 'entity_destroy') {
    entityPackets.push({
      name: metadata.name,
      entityId: data?.entityId,
      entityIds: data?.entityIds,
      type: data?.type
    })
  }
})

function waitFor(predicate, description, timeout = timeoutMs) {
  return new Promise((resolve, reject) => {
    const started = Date.now()
    const timer = setInterval(() => {
      try {
        const result = predicate()
        if (result) {
          clearInterval(timer)
          resolve(result)
        } else if (Date.now() - started >= timeout) {
          clearInterval(timer)
          reject(new Error(
            `Timed out waiting for ${description}. Messages: ${messages.join(' | ')}. ` +
            `Recent entity packets: ${JSON.stringify(entityPackets.slice(-80))}`
          ))
        }
      } catch (error) {
        clearInterval(timer)
        reject(error)
      }
    }, 50)
  })
}

async function rightClickBlock(target, cursorHeight = 0.5, cursorInset = 0, includeOffhand = false) {
  const swingArm = bot.swingArm
  bot.swingArm = () => {}
  try {
    const westFace = target.position.offset(-1, 0, 0).minus(target.position)
    const westFaceCenter = target.position.offset(cursorInset, cursorHeight, 0.5).minus(target.position)
    await bot.activateBlock(target, westFace, westFaceCenter)
    if (includeOffhand) {
      bot._client.write('block_place', {
        location: target.position,
        direction: 4,
        hand: 1,
        cursorX: cursorInset,
        cursorY: cursorHeight,
        cursorZ: 0.5,
        insideBlock: false,
        sequence: 0,
        worldBorderHit: false
      })
    }
  } finally {
    bot.swingArm = swingArm
  }
}

async function leftClickBlock(target) {
  const packet = {
    location: target.position,
    face: 1
  }
  bot._client.write('block_dig', { ...packet, status: 0 })
  bot.swingArm('right')
  await bot.waitForTicks(1)
  bot._client.write('block_dig', { ...packet, status: 1 })
  await bot.waitForTicks(2)
}

function blockProperty(position, property) {
  return bot.blockAt(position)?.getProperties()?.[property]
}

function spawnedDisplays(packetOffset) {
  return entityPackets.slice(packetOffset).filter(packet =>
    packet.name.includes('spawn_entity') &&
    (packet.type === bot.registry.entitiesByName.item_display.id ||
      packet.type === bot.registry.entitiesByName.block_display.id)
  )
}

function waitForOutline(packetOffset, description) {
  return waitFor(() => spawnedDisplays(packetOffset).find(packet =>
    packet.type === bot.registry.entitiesByName.item_display.id
  ), description)
}

// Every loaded block column around the target, so a lost chunk section shows up as a change.
function surroundingColumns(target) {
  const columns = []
  for (let dx = -18; dx <= 18; dx += 3) {
    for (let dz = -18; dz <= 18; dz += 3) {
      columns.push(bot.blockAt(target.position.offset(dx, -1, dz))?.name ?? 'unloaded')
    }
  }
  return columns
}

async function exerciseFreezeLifecycle(target, expectedBlockName) {
  const columnsBefore = surroundingColumns(target)
  const packetOffset = entityPackets.length
  await rightClickBlock(target)

  const outline = await waitForOutline(packetOffset, 'frozen block outline')
  await bot.waitForTicks(5)
  assert.equal(
    bot.blockAt(target.position)?.name,
    expectedBlockName,
    'a frozen block must stay visible as its frozen state instead of the server anchor'
  )

  // Leave and re-enter the chunk: the client drops entities and receives the barrier anchor again.
  const home = bot.entity.position.clone()
  bot.chat(`/tp ${Math.floor(home.x) + 2000} ${Math.floor(home.y)} ${Math.floor(home.z)}`)
  await waitFor(() => bot.entity.position.distanceTo(home) > 1000, 'teleport away')
  await bot.waitForTicks(40)
  const reloadOffset = entityPackets.length
  bot.chat(`/tp ${home.x} ${home.y} ${home.z}`)
  await waitFor(() => bot.entity.position.distanceTo(home) < 1, 'teleport back')
  const replayedOutline = await waitForOutline(reloadOffset, 'outline after chunk reload')
  await waitFor(
    () => bot.blockAt(target.position)?.name === expectedBlockName,
    `${expectedBlockName} frozen state after chunk reload`
  )
  // Chunks arrive gradually after a teleport; a chunk the client dropped never comes back.
  await waitFor(
    () => JSON.stringify(surroundingColumns(target)) === JSON.stringify(columnsBefore),
    'the chunks around a frozen block to arrive intact after a reload'
  )

  await bot.waitForTicks(5)
  await bot.lookAt(target.position.offset(0.5, 0.5, 0.5), true)
  await rightClickBlock(bot.blockAt(target.position))

  await waitFor(
    () => entityPackets.slice(reloadOffset)
      .filter(packet => packet.name === 'entity_destroy')
      .some(packet => Array.from(packet.entityIds ?? []).includes(replayedOutline.entityId)),
    'outline removal'
  )

  await bot.waitForTicks(10)
  const displayEntityIds = new Set(spawnedDisplays(packetOffset).map(packet => packet.entityId))
  assert.deepEqual(
    [...displayEntityIds],
    [outline.entityId],
    'one outline per frozen block, and unfreezing must not freeze a block behind the target'
  )
  await waitFor(
    () => bot.blockAt(target.position)?.name === expectedBlockName,
    `${expectedBlockName} block restoration`
  )
}

async function setBlock(position, state) {
  bot.chat(`/setblock ${position.x} ${position.y} ${position.z} minecraft:${state}`)
  const name = state.split('[')[0]
  const block = await waitFor(() => {
    const current = bot.blockAt(position)
    return current?.name === name ? current : null
  }, `${state} block`)
  await bot.waitForTicks(5)
  return block
}

async function waitForMessageAfter(offset, pattern, description) {
  await waitFor(() => messages.slice(offset).some(message => pattern.test(message)), description)
}

async function serverBlockMatches(position, state) {
  const offset = messages.length
  bot.chat(`/execute if block ${position.x} ${position.y} ${position.z} minecraft:${state}`)
  const reply = await waitFor(() => messages.slice(offset).find(message => /Test (passed|failed)/.test(message)),
    `server state of ${state}`)
  return reply.includes('passed')
}

// Pasting onto a block must keep every copied property, and skip values the target does not allow.
async function exerciseCopyMode(position) {
  const messageOffset = messages.length
  bot.chat('/dsp mode copy')
  await waitForMessageAfter(messageOffset, /copy|複製/i, 'copy mode confirmation')
  await bot.lookAt(position.offset(0.5, 0.5, 0.5), true)

  const updates = []
  const recordUpdate = (_, block) => updates.push(`${block.name}${JSON.stringify(block.getProperties())}`)
  bot.on(`blockUpdate:${position}`, recordUpdate)
  const source = await setBlock(position, 'note_block[note=7,powered=true]')
  const sourceIntact = await serverBlockMatches(position, 'note_block[note=7,powered=true]')
  await leftClickBlock(source)
  await setBlock(position, 'stone')
  await rightClickBlock(await setBlock(position, 'note_block[note=0,powered=false]'))
  await waitFor(() => Number(blockProperty(position, 'note')) === 7, 'pasted note')
  const powered = blockProperty(position, 'powered')
  const pasteIntact = await serverBlockMatches(position, 'note_block[note=7,powered=true]')
  bot.removeListener(`blockUpdate:${position}`, recordUpdate)
  assert.ok(powered === true && pasteIntact, 'every copied property must be pasted: ' +
    JSON.stringify({ powered, sourceIntact, pasteIntact, updates }))

  await leftClickBlock(await setBlock(position, 'barrel[facing=up,open=true]'))
  await setBlock(position, 'stone')
  await rightClickBlock(await setBlock(position, 'oak_trapdoor[facing=north,open=false]'))
  await waitFor(() => blockProperty(position, 'open') === true, 'compatible property next to an incompatible one')
  assert.equal(blockProperty(position, 'facing'), 'north', 'a facing the target does not allow must be skipped')
}

try {
  await new Promise((resolve, reject) => {
    const timeout = setTimeout(() => reject(new Error('Timed out waiting for Mineflayer spawn')), timeoutMs)
    bot.once('spawn', () => {
      clearTimeout(timeout)
      resolve()
    })
    bot.once('error', reject)
    bot.once('kicked', reason => reject(new Error(`Mineflayer was kicked: ${reason}`)))
  })

  bot.setSettings({ locale: 'zh_TW' })
  await bot.waitForTicks(10)

  bot.chat('/dsp give')
  const debugStick = await waitFor(
    () => bot.inventory.items().find(item => item.name === 'blaze_rod'),
    'DebugStickPro item'
  )
  await waitFor(
    () => messages.some(message => message.includes('已將除錯棒給予')),
    'Traditional Chinese locale response'
  )
  await bot.equip(debugStick, 'hand')
  await bot.waitForTicks(20)

  const targetPosition = bot.entity.position.floored().offset(1, 0, 0)
  bot.chat(`/setblock ${targetPosition.x} ${targetPosition.y} ${targetPosition.z} minecraft:candle[lit=false]`)
  const candle = await waitFor(() => {
    const block = bot.blockAt(targetPosition)
    return block?.name === 'candle' ? block : null
  }, 'integration-test candle block')
  await bot.lookAt(candle.position.offset(0.5, 0.2, 0.5), true)

  // The first right click initializes CandleData; one left click then advances to LightableData.
  await rightClickBlock(candle, 0.2, 0.4375)
  await leftClickBlock(bot.blockAt(targetPosition))
  bot.chat(`/setblock ${targetPosition.x} ${targetPosition.y} ${targetPosition.z} minecraft:candle[lit=false]`)
  await waitFor(
    () => blockProperty(targetPosition, 'lit') === false,
    'candle selection reset'
  )

  bot.setControlState('sneak', true)
  await bot.waitForTicks(2)
  await rightClickBlock(candle, 0.2, 0.4375)
  await waitFor(
    () => blockProperty(targetPosition, 'lit') === true,
    'candle lighting while sneaking'
  )

  bot.setControlState('sneak', false)
  await bot.waitForTicks(2)
  bot.chat(`/setblock ${targetPosition.x} ${targetPosition.y} ${targetPosition.z} minecraft:candle[lit=false]`)
  await waitFor(
    () => blockProperty(targetPosition, 'lit') === false,
    'unlit candle reset'
  )
  await rightClickBlock(bot.blockAt(targetPosition), 0.2, 0.4375, true)
  await bot.waitForTicks(10)
  assert.equal(
    blockProperty(targetPosition, 'lit'),
    true,
    'Classic mode must light a candle without sneaking'
  )

  await exerciseCopyMode(targetPosition)

  bot.chat('/dsp mode freeze')
  await waitFor(
    () => messages.some(message => /freeze|凍結/i.test(message)),
    'freeze mode confirmation'
  )
  await bot.waitForTicks(10)

  bot.chat(`/setblock ${targetPosition.x} ${targetPosition.y} ${targetPosition.z} minecraft:stone`)
  const target = await waitFor(() => {
    const block = bot.blockAt(targetPosition)
    return block?.name === 'stone' ? block : null
  }, 'integration-test stone block')
  assert.ok(target)
  await bot.waitForTicks(10)
  await bot.lookAt(target.position.offset(0.5, 0.5, 0.5), true)

  await exerciseFreezeLifecycle(target, 'stone')

  bot.chat(`/setblock ${targetPosition.x} ${targetPosition.y} ${targetPosition.z} minecraft:barrier`)
  const barrier = await waitFor(() => {
    const block = bot.blockAt(targetPosition)
    return block?.name === 'barrier' ? block : null
  }, 'integration-test barrier block')
  await bot.waitForTicks(10)
  await bot.lookAt(barrier.position.offset(0.5, 0.5, 0.5), true)
  await exerciseFreezeLifecycle(barrier, 'barrier')

  console.log(JSON.stringify({
    version,
    locale: 'zh_TW',
    command: true,
    candleWithoutSneaking: true,
    copyMode: true,
    miniMessageItem: debugStick.customName?.toString() ?? debugStick.displayName,
    outline: 'item_display',
    fakeFrozenBlock: true,
    chunkReload: true,
    removal: true,
    barrierRestoration: true
  }))
} finally {
  bot.quit('DebugStickPro E2E complete')
}
