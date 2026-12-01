<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">品牌标识、Design Tokens 与 TOP 0 合规红线</h1>
        <p class="page-desc">源自高保真原型系统 · 长护云枢（LONGCARE HUB）· WCAG AA 4.5:1</p>
      </div>
      <div class="page-actions">
        <span class="badge b-teal">Design Token Driven</span>
        <span class="badge b-gray">四端分层配色</span>
      </div>
    </div>

    <div class="stack">
      <section class="card">
        <div class="card-head"><div class="card-title"><svg class="icon"><use href="#i-star" /></svg>主组合标志 · 长护云三段抽象</div></div>
        <div class="card-body row" style="gap: 28px">
          <div style="display: flex; align-items: center; gap: 16px; padding: 24px 32px; background: var(--surface-2); border: 1px solid var(--line-2); border-radius: 14px">
            <BrandMark :size="60" />
            <div>
              <div style="font-size: 28px; font-weight: 780; letter-spacing: -.5px; line-height: 1.15">长护云枢</div>
              <div style="font-size: 10px; font-weight: 700; letter-spacing: 1.9px; color: var(--muted); margin-top: 3px">LONGCARE HUB</div>
            </div>
          </div>
          <div class="stack" style="flex: 1; min-width: 240px">
            <div><b>云 · 长</b>：三瓣云头对应总部、加盟商、站点三级联动架构。</div>
            <div><b>枢 · 一点</b>：云心嵌琥珀点，全标识唯一暖色，代表被照护的长辈。</div>
            <div><b>护 · 承托</b>：平直承托底缘，象征合规稳健托底。</div>
          </div>
        </div>
      </section>

      <section class="card">
        <div class="card-head"><div class="card-title"><svg class="icon"><use href="#i-layers" /></svg>色彩令牌 · Color Tokens</div></div>
        <div class="card-body">
          <div class="token-row">
            <div v-for="[hex, name] in swatches" :key="name" class="swatch">
              <div class="c" :style="{ background: hex }"></div>
              <div class="m"><b>{{ name }}</b><span>{{ hex }}</span></div>
            </div>
          </div>
        </div>
      </section>

      <section class="card">
        <div class="card-head"><div class="card-title"><svg class="icon"><use href="#i-shield" /></svg>TOP 0 全局红线 · 绝对开发禁区</div></div>
        <div class="card-body stack">
          <div v-for="(r, i) in redlines" :key="i" class="redline">
            <svg class="icon"><use href="#i-alert" /></svg>
            <div><b>红线 {{ i + 1 }}</b> · {{ r }}</div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import BrandMark from '../components/BrandMark.vue'

const swatches = [
  ['#0D9488', '品牌主色 Primary'],
  ['#0F766E', '主色深 Primary-600'],
  ['#D97706', '强调色 Accent'],
  ['#16A34A', '成功 Success'],
  ['#F59E0B', '警告 Warning'],
  ['#DC2626', '危险 Danger'],
  ['#0284C7', '信息 Info'],
  ['#7C3AED', '紫罗兰 Violet'],
  ['#0F172A', '正文 Ink'],
  ['#F5F8F8', '背景 Background'],
]

const redlines = [
  '目录口径唯一：国家 36 项为准，严禁写入“鼻饲护理”等非标准项。',
  '双账套物理隔离：medicare_settlement 与 commercial_settlement 分表，自费项目严禁进入医保报文。',
  '资金不落 SaaS：只输出清分指令与账单明细，银行通道完成分账，过渡期线下双人复核留痕。',
  '签字纸质与电子双轨：护理人员与家属分别确认，不得代签，缺签记录单无效。',
  '本期硬件边界：定位、打卡、水印相机必须交付；蓝牙/NFC、视频连线只保留扩展点。',
  '规则可变单据不可变：执行期快照冻结编码、名称、SOP JSON、单价与规则版本。',
  '政府接口仅单向输出：IF-08 仅单向脱敏导出，本次不建设政府侧监管操作功能。',
]
</script>
