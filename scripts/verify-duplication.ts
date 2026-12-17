/**
 * 重复代码门禁：出现基线之外的克隆即失败。
 *
 * 语料由 git 给出（已跟踪与未跟踪但未被忽略的文件），语种由 jscpd 按扩展名自动选择，语料范围由 .gitignore 决定。
 * 指纹为「文件对 + 片段行数 + 归一化行尾后的内容摘要」，不含行号，无关改动不会让它失效。
 * 基线只允许调低：每次运行先删掉已消除的指纹并回写，新增仍须人工处理，确实无法消除的
 * 才调高，并在提交信息里说明理由。模板交付时基线为空：模板自身出现重复即纠正模板本身。
 *
 * 用法：tsx scripts/verify-duplication.ts [--update]
 *   --update  按当前扫描结果整体重写基线。
 *
 * @module scripts/verify-duplication
 */

import { createHash } from 'node:crypto'
import { execFileSync } from 'node:child_process'
import { existsSync, readFileSync, writeFileSync } from 'node:fs'
import { relative, resolve } from 'node:path'
import { detectClones } from 'jscpd'
import { duplicationConfig, repoRoot } from './doc-system.config.ts'
import { gateHint } from './gate-hint.ts'

const root = repoRoot
const baselinePath = resolve(root, 'baselines', 'duplication-baseline.json')

/** 扫描参数；与基线记录不符即视为基线失效。 */
const MIN_LINES = 5
const MIN_TOKENS = 50

/** 失败时逐条列出的指纹上限，全量会把第一条真正的重复挤出视野。 */
const DETAIL_LIMIT = 20

/** 基线文件的内容。 */
interface Baseline {
  readonly note: string
  readonly minLines: number
  readonly minTokens: number
  readonly count: number
  readonly fingerprints: readonly string[]
}

/** 列出待扫描的源码：git ls-files 应用 .gitignore，node_modules 与产物永不进入。 */
function sourceFiles(): string[] {
  // 语料由 git 给出并逐级应用 .gitignore；node_modules、构建产物与本地配置永不进入扫描。
  // 非代码后缀（资源、文档、配置）排除：XML 图标等资源必然重复，不属于代码重复门禁的语料。
  const list = (extra: readonly string[]): string[] =>
    execFileSync('git', ['ls-files', '-z', ...extra], { cwd: root, encoding: 'utf8' })
      .split('\0')
      .filter(Boolean)
  // gitlink（mode 160000）是外部子模块；jscpd 会递归进入其中的 C++ 源码，
  // 把第三方代码算进本仓库重复，也拖慢扫描。子模块内容不由本仓库拥有。
  const gitlinks = new Set(
    execFileSync('git', ['ls-files', '-s', '-z'], { cwd: root, encoding: 'utf8' })
      .split('\0')
      .filter((line) => line.startsWith('160000 '))
      .map((line) => line.slice(line.indexOf('\t') + 1)),
  )
  return [...list(['--cached']), ...list(['--others', '--exclude-standard'])]
    .filter((path) => !gitlinks.has(path))
    .filter((path) => !duplicationConfig.excludedExtensions.includes(path.slice(path.lastIndexOf('.')).toLowerCase()))
    .map((path) => resolve(root, path).replaceAll('\\', '/'))
    .filter((path) => existsSync(path))
}

/** 一段克隆。 */
type Clone = Awaited<ReturnType<typeof detectClones>>[number]

/** 扫描语料中的克隆。jscpd 对 Windows 反斜杠路径会静默扫不到，路径统一为正斜杠。 */
function scanClones(): Clone[] {
  return detectClones({
    path: sourceFiles(),
    minLines: MIN_LINES,
    minTokens: MIN_TOKENS,
    absolute: true,
    silent: true,
    reporters: [],
  })
}

/** 归一化行尾后摘要片段；两侧取字节序较小者，使指纹与 A/B 归属无关。 */
function fragmentDigest(a: string, b: string): string {
  const normalize = (text: string): string => text.replace(/\r\n?/g, '\n')
  const [head, tail] = [normalize(a), normalize(b)].sort()
  return createHash('sha256').update(`${head}\u0000${tail}`).digest('hex').slice(0, 16)
}

/** 把克隆折成不含行号的指纹。 */
function fingerprintOf(clone: Clone): string {
  const pair = [clone.duplicationA.sourceId, clone.duplicationB.sourceId]
    .map((name) => relative(root, name).split('\\').join('/'))
    .sort()
    .join('|')
  const a = clone.duplicationA.fragment ?? ''
  const b = clone.duplicationB.fragment ?? ''
  const lines = Math.min(a.split('\n').length, b.split('\n').length)
  return `${pair}|${lines}|${fragmentDigest(a, b)}`
}

/** 统计指纹出现次数。 */
function countByFingerprint(list: readonly string[]): Map<string, number> {
  const counts = new Map<string, number>()
  for (const item of list) counts.set(item, (counts.get(item) ?? 0) + 1)
  return counts
}

/** 一层重复：标识与说明。 */
const LAYERS = [
  { id: 'p0', title: '跨模块生产逻辑' },
  { id: 'p1', title: '同模块生产逻辑' },
  { id: 'p2', title: '平台镜像实现' },
  { id: 'p3', title: 'import 与包声明块' },
  { id: 'p4', title: '子模块生产代码' },
  { id: 'p5', title: '主仓测试代码' },
  { id: 'p6', title: '子模块测试代码' },
] as const

/** 判断一组源码行去掉空行、注释与注解后，是否只剩 import、package 或 use 声明。 */
function isDeclarationsOnly(lines: readonly string[]): boolean {
  const payload = lines
    .map((line) => line.trim())
    .filter((line) => line !== '' && !/^(?:\/\/|\/\*|\*|@|#(?!include))/.test(line))
  return payload.length > 0 && payload.every((line) => /^(?:import |package |use |#include |extern crate |mod )/.test(line))
}

/**
 * 判断克隆某一侧是否只覆盖声明行。
 *
 * jscpd 的字节区间对齐到词元，片段末尾常带上一段截断的下一行（如 `private` 或 KDoc 开头），
 * 直接按片段文本判定会把纯 import 块误判为逻辑重复。按行号回读源码完整行再判定：
 * 行数取自片段，内容取自源码，使截断行还原为它原本的注释或声明。
 */
function isImportOnlySide(sourceId: string, fragment: string, startLine: number): boolean {
  let text: string
  try {
    text = readFileSync(sourceId, 'utf8')
  } catch {
    return isDeclarationsOnly(fragment.split(/\r?\n/))
  }
  const count = fragment.replace(/\r\n?/g, '\n').split('\n').length
  return isDeclarationsOnly(text.split(/\r?\n/).slice(startLine - 1, startLine - 1 + count))
}

/** 判断两侧片段是否都只由声明构成。 */
function isImportOnly(clone: Clone): boolean {
  return (
    isImportOnlySide(clone.duplicationA.sourceId, clone.duplicationA.fragment ?? '', clone.duplicationA.start.line) &&
    isImportOnlySide(clone.duplicationB.sourceId, clone.duplicationB.fragment ?? '', clone.duplicationB.start.line)
  )
}

/** 判断路径是否属于测试源码。 */
function isTestPath(path: string): boolean {
  return /(^|\/)(?:test|androidTest|jvmTest|commonTest)\/|Test\.(?:kt|kts|ts)$/.test(path)
}

/** 判断路径是否属于外部子模块。 */
function isSubmodulePath(path: string): boolean {
  return duplicationConfig.submodulePrefixes.some((prefix) => path.startsWith(prefix))
}

/** 判断两侧是否是同一源码的 androidMain 与 jvmMain 实现。 */
function isPlatformMirror(a: string, b: string): boolean {
  const platform = /\.(?:android|jvm)\.(?:kt|ts)$/
  if (!platform.test(a) || !platform.test(b)) return false
  const stem = (path: string): string => (path.split('/').pop() ?? '').replace(platform, '')
  return stem(a) === stem(b)
}

/** 把一条克隆归入一层。 */
function layerOf(clone: Clone): string {
  const a = relative(root, clone.duplicationA.sourceId).split('\\').join('/')
  const b = relative(root, clone.duplicationB.sourceId).split('\\').join('/')
  const submodule = isSubmodulePath(a) || isSubmodulePath(b)
  const test = isTestPath(a) || isTestPath(b)
  if (isImportOnly(clone)) return submodule ? 'p4' : 'p3'
  if (submodule) return test ? 'p6' : 'p4'
  if (test) return 'p5'
  if (isPlatformMirror(a, b)) return 'p2'
  return a.split('/')[0] === b.split('/')[0] ? 'p1' : 'p0'
}

/** 按层统计克隆数量。 */
function countByLayer(clones: readonly Clone[]): Map<string, number> {
  const counts = new Map<string, number>()
  for (const clone of clones) {
    const layer = layerOf(clone)
    counts.set(layer, (counts.get(layer) ?? 0) + 1)
  }
  return counts
}

/** 输出分层统计。 */
function reportLayers(counts: Map<string, number>, write: (line: string) => void): void {
  for (const layer of LAYERS) {
    const count = counts.get(layer.id) ?? 0
    if (count > 0) write(`verify-duplication: ${layer.id} ${layer.title}: ${count}`)
  }
}

/** 写出基线。 */
function writeBaseline(accepted: readonly string[]): void {
  const sorted = [...accepted].sort()
  const baseline: Baseline = {
    note: '已接受的重复指纹；只允许调低。调高须先确认无法消除，并在提交信息里说明理由。',
    minLines: MIN_LINES,
    minTokens: MIN_TOKENS,
    count: sorted.length,
    fingerprints: sorted,
  }
  writeFileSync(baselinePath, `${JSON.stringify(baseline, null, 2)}\n`)
}

/** 读取并校验基线；扫描参数不符即失效。 */
function readBaseline(): { baseline: Baseline } | { error: string } {
  if (!existsSync(baselinePath)) {
    return { error: `missing baseline ${relative(root, baselinePath).split('\\').join('/')}; regenerate it with --update` }
  }
  const baseline = JSON.parse(readFileSync(baselinePath, 'utf8')) as Baseline
  if (baseline.minLines !== MIN_LINES || baseline.minTokens !== MIN_TOKENS) {
    return { error: 'baseline scan parameters changed; regenerate it with --update' }
  }
  return { baseline }
}

const clones = await scanClones()
const current = clones.map(fingerprintOf)
const layers = countByLayer(clones)

if (process.argv.includes('--update')) {
  writeBaseline(current)
  console.log(`verify-duplication: baseline rewritten with ${current.length} clone(s).`)
  process.exit(0)
}

const read = readBaseline()
if ('error' in read) {
  console.error(`verify-duplication: ${read.error}`)
  console.error(gateHint('verify-duplication'))
  process.exit(1)
}

const seen = countByFingerprint(current)
// 已消除的指纹当场出局：只做减法，新增不会被自动接受。
const remaining = new Map(seen)
const kept: string[] = []
for (const item of read.baseline.fingerprints) {
  const left = remaining.get(item) ?? 0
  if (left > 0) {
    kept.push(item)
    remaining.set(item, left - 1)
  }
}
let baselineEntries = read.baseline.fingerprints
if (kept.length < baselineEntries.length) {
  writeBaseline(kept)
  console.log(`verify-duplication: baseline lowered from ${baselineEntries.length} to ${kept.length}; commit the smaller baseline.`)
  baselineEntries = kept
}
const known = countByFingerprint(baselineEntries)
const added: string[] = []
for (const [item, times] of seen) {
  for (let index = known.get(item) ?? 0; index < times; index += 1) added.push(item)
}

if (added.length > 0) {
  console.error(`verify-duplication: ${added.length} clone(s) beyond the accepted baseline (accepted ${baselineEntries.length}, current ${current.length}):`)
  reportLayers(layers, console.error)
  for (const item of added.slice(0, DETAIL_LIMIT)) console.error(`  - ${item}`)
  if (added.length > DETAIL_LIMIT) console.error(`  … ${added.length - DETAIL_LIMIT} more`)
  console.error('Eliminate the duplication and rerun; --update requires a reason in the commit message.')
  console.error(gateHint('verify-duplication'))
  process.exit(1)
}

console.log(`verify-duplication: ${current.length} clone(s), none beyond the accepted baseline of ${baselineEntries.length}.`)
reportLayers(layers, console.log)
