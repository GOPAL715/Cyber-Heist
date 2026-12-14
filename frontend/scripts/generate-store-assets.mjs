/**
 * Store asset generator (Phase 125).
 *
 * Redraws every launcher-icon and splash PNG the Capacitor templates
 * ship, in place and at each file's existing dimensions: navy field,
 * neon hexagon ring, magenta bolt. Dependency-free (zlib + a CRC
 * table) so it runs anywhere Node does. Foreground adaptive-icon
 * PNGs get a transparent surround with the design inside the
 * safe zone; legacy icons, iOS icons and splashes are opaque.
 *
 * Run: node scripts/generate-store-assets.mjs
 */
import { deflateSync } from 'node:zlib'
import { readFileSync, readdirSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const here = dirname(fileURLToPath(import.meta.url))
const frontendRoot = join(here, '..')

const CRC_TABLE = (() => {
  const table = new Uint32Array(256)
  for (let n = 0; n < 256; n++) {
    let c = n
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1
    table[n] = c >>> 0
  }
  return table
})()

function crc32(buffer) {
  let crc = 0xffffffff
  for (const byte of buffer) crc = CRC_TABLE[(crc ^ byte) & 0xff] ^ (crc >>> 8)
  return (crc ^ 0xffffffff) >>> 0
}

function chunk(type, data) {
  const length = Buffer.alloc(4)
  length.writeUInt32BE(data.length, 0)
  const body = Buffer.concat([Buffer.from(type, 'ascii'), data])
  const crc = Buffer.alloc(4)
  crc.writeUInt32BE(crc32(body), 0)
  return Buffer.concat([length, body, crc])
}

function encodePng(width, height, pixelAt) {
  const stride = width * 4
  const raw = Buffer.alloc((stride + 1) * height)
  for (let y = 0; y < height; y++) {
    const rowStart = y * (stride + 1)
    raw[rowStart] = 0 // filter: none
    for (let x = 0; x < width; x++) {
      const [r, g, b, a] = pixelAt(x, y)
      const offset = rowStart + 1 + x * 4
      raw[offset] = r
      raw[offset + 1] = g
      raw[offset + 2] = b
      raw[offset + 3] = a
    }
  }
  const ihdr = Buffer.alloc(13)
  ihdr.writeUInt32BE(width, 0)
  ihdr.writeUInt32BE(height, 4)
  ihdr[8] = 8 // bit depth
  ihdr[9] = 6 // colour type RGBA
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk('IHDR', ihdr),
    chunk('IDAT', deflateSync(raw, { level: 9 })),
    chunk('IEND', Buffer.alloc(0)),
  ])
}

function pngSize(buffer) {
  return { width: buffer.readUInt32BE(16), height: buffer.readUInt32BE(20) }
}

const NEON = [45, 212, 255]
const MAGENTA = [232, 79, 216]
const BG_TOP = [13, 22, 44]
const BG_BOTTOM = [7, 11, 24]

// Pointy-top hexagon vertices before scaling.
const HEXAGON = Array.from({ length: 6 }, (_, i) => {
  const angle = Math.PI / 2 + (i * Math.PI) / 3
  return [Math.cos(angle), -Math.sin(angle)]
})
const BOLT = [
  [0.10, -0.34],
  [-0.13, 0.03],
  [-0.01, 0.03],
  [-0.10, 0.34],
  [0.15, -0.05],
  [0.03, -0.05],
]

function distanceToSegment(px, py, ax, ay, bx, by) {
  const dx = bx - ax
  const dy = by - ay
  const lengthSq = dx * dx + dy * dy
  const t = lengthSq === 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / lengthSq))
  const cx = ax + t * dx
  const cy = ay + t * dy
  return Math.hypot(px - cx, py - cy)
}

function pointInPolygon(px, py, polygon) {
  let inside = false
  for (let i = 0, j = polygon.length - 1; i < polygon.length; j = i++) {
    const [xi, yi] = polygon[i]
    const [xj, yj] = polygon[j]
    if (yi > py !== yj > py && px < ((xj - xi) * (py - yi)) / (yj - yi) + xi) {
      inside = !inside
    }
  }
  return inside
}

function makePixelFn(width, height, mode) {
  const minDim = Math.min(width, height)
  const supersample = minDim >= 128 ? 2 : 1
  const designScale = mode === 'foreground' ? 0.62 : mode === 'splash' ? 0.55 : 1
  const radius = 0.34 * minDim * designScale
  const thickness = Math.max(1.5, 0.045 * minDim * designScale)
  const cx = width / 2
  const cy = height / 2
  const hexagon = HEXAGON.map(([x, y]) => [cx + x * radius, cy + y * radius])
  const bolt = BOLT.map(([x, y]) => [cx + x * radius * 1.35, cy + y * radius * 1.35])

  const sample = (x, y) => {
    if (mode !== 'foreground') {
      const t = height === 1 ? 0 : y / (height - 1)
      const bg = BG_TOP.map((c, i) => Math.round(c + (BG_BOTTOM[i] - c) * t))
      if (pointInPolygon(x, y, bolt)) return [...MAGENTA, 255]
      let nearest = Infinity
      for (let i = 0; i < hexagon.length; i++) {
        const [ax, ay] = hexagon[i]
        const [bx, by] = hexagon[(i + 1) % hexagon.length]
        nearest = Math.min(nearest, distanceToSegment(x, y, ax, ay, bx, by))
      }
      if (nearest < thickness) return [...NEON, 255]
      return [...bg, 255]
    }
    if (pointInPolygon(x, y, bolt)) return [...MAGENTA, 255]
    let nearest = Infinity
    for (let i = 0; i < hexagon.length; i++) {
      const [ax, ay] = hexagon[i]
      const [bx, by] = hexagon[(i + 1) % hexagon.length]
      nearest = Math.min(nearest, distanceToSegment(x, y, ax, ay, bx, by))
    }
    if (nearest < thickness) return [...NEON, 255]
    return [0, 0, 0, 0]
  }

  return (x, y) => {
    if (supersample === 1) return sample(x + 0.5, y + 0.5)
    const sum = [0, 0, 0, 0]
    for (const oy of [0.25, 0.75]) {
      for (const ox of [0.25, 0.75]) {
        const c = sample(x + ox, y + oy)
        for (let i = 0; i < 4; i++) sum[i] += c[i]
      }
    }
    return sum.map((v) => Math.round(v / 4))
  }
}

function regenerate(path, mode) {
  const existing = readFileSync(path)
  const { width, height } = pngSize(existing)
  writeFileSync(path, encodePng(width, height, makePixelFn(width, height, mode)))
  console.log(`${mode.padEnd(10)} ${width}x${height}  ${path.replace(frontendRoot, '')}`)
}

const resDir = join(frontendRoot, 'android', 'app', 'src', 'main', 'res')
for (const entry of readdirSync(resDir, { withFileTypes: true })) {
  if (!entry.isDirectory()) continue
  for (const file of readdirSync(join(resDir, entry.name))) {
    if (!file.endsWith('.png')) continue
    const path = join(resDir, entry.name, file)
    if (file.startsWith('splash')) regenerate(path, 'splash')
    else if (file.includes('foreground')) regenerate(path, 'foreground')
    else regenerate(path, 'icon')
  }
}

const iosIcon = join(frontendRoot, 'ios', 'App', 'App', 'Assets.xcassets', 'AppIcon.appiconset', 'AppIcon-512@2x.png')
regenerate(iosIcon, 'icon')
console.log('store assets regenerated')
