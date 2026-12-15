<template>
  <view class="page-container">
    <view class="paper-grain"></view>

    <!-- 自定义导航栏 -->
    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="nav-back" @click="onBack">
          <uni-icons type="arrow-left" color="#1C1B18" size="20"></uni-icons>
        </view>
        <view class="nav-titles">
          <text class="nav-title">危化品标签</text>
          <text class="nav-en">SAFETY LABEL</text>
        </view>
      </view>
    </view>

    <view :style="{ height: (44 + statusBarHeight) + 'px' }"></view>

    <view class="content" v-if="loading">
      <view class="loading-container">
        <uni-load-more status="loading" :content-text="{contentrefresh: '正在装配标签...'}"></uni-load-more>
      </view>
    </view>

    <!-- 工作台入口无 id：先检索并选择化学品（原实现把选择器嵌在 label 非空分支内，无 id 时不可达） -->
    <view class="content" v-else-if="!chemicalId">
      <view class="picker">
        <view class="plate">
          <text class="plate-k">SELECT · 选择化学品</text>
          <text class="plate-v">输入中文名、别名或 CAS 号，检索后点选即可查看其法定标签要素。</text>
        </view>

        <view class="search-box">
          <input
            v-model="keyword"
            type="text"
            class="search-input"
            placeholder="中文名 / 别名 / CAS NO"
            placeholder-class="search-ph"
            confirm-type="search"
            @confirm="onSearch"
          />
          <view class="search-go" @click="onSearch">
            <uni-icons type="search" color="#1B4F8C" size="18"></uni-icons>
          </view>
        </view>

        <view class="doc-list" v-if="candidates.length">
          <view class="doc" v-for="item in candidates" :key="item.id" @click="pick(item)">
            <view class="col">
              <text class="nm">{{ item.productName }}</text>
              <text class="sub">CAS {{ item.casNumber || '未登记' }}</text>
            </view>
            <uni-icons type="right" color="#C7BFA9" size="14"></uni-icons>
          </view>
        </view>
        <view class="empty" v-else-if="searched">无匹配化学品</view>
        <view class="empty" v-else>请输入关键字检索</view>
      </view>
    </view>

    <!-- 带 id 进入但未取到标签：展示原因并提供重试 -->
    <view class="content" v-else-if="!label">
      <view class="empty">未找到对应的 MSDS 记录</view>
      <view class="empty-detail" v-if="errorMsg">{{ errorMsg }}</view>
      <view class="retry-btn" @click="retry">重新加载</view>
    </view>

    <view class="content" v-else>
      <block>
        <!-- ============ 合规状态条 ============ -->
        <view class="pass-card" :class="statusClass">
          <view class="hd">
            <text class="t">{{ statusTitle }}</text>
            <text class="e">GB 15258-2009</text>
          </view>
          <view class="bd">
            <text class="status-line" v-if="compliance.pass">
              法定要素齐备，可在电脑端打印工作台打印。
            </text>
            <text class="status-line" v-else-if="hasBlocking">
              下列法定要素缺失，手机端仅供查看，<text class="hl">不可打印</text>，请到电脑端打印工作台补录后打印。
            </text>
            <text class="status-line" v-else>
              企业档案尚待补录，<text class="hl">不阻断打印</text>，可在电脑端打印工作台直接输出（缺项处标注「待补录」）。
            </text>

            <view class="issue" v-for="(m, i) in compliance.missing" :key="'m' + i">
              <text class="issue-el">{{ m.element }}</text>
              <text class="issue-cl">{{ m.clause }}</text>
              <text class="issue-tag" v-if="m.blocking">阻断</text>
              <text class="issue-d" v-if="m.detail">{{ m.detail }}</text>
            </view>

            <view class="issue" v-for="(w, i) in compliance.warnings" :key="'w' + i">
              <text class="issue-el">{{ w.element }}</text>
              <text class="issue-cl">{{ w.clause }}</text>
              <text class="issue-d" v-if="w.detail">{{ w.detail }}</text>
            </view>

            <!-- 待补录项（企业档案等运维数据）：不阻断打印输出 -->
            <view class="issue" v-for="(pd, i) in compliance.pending" :key="'p' + i">
              <text class="issue-el">{{ pd.element }}</text>
              <text class="issue-cl">{{ pd.clause }}</text>
              <text class="issue-tag pending">待补录</text>
              <text class="issue-d" v-if="pd.detail">{{ pd.detail }}</text>
            </view>
          </view>
        </view>

        <!-- ============ 标签本体（GB 黑白红框法规区） ============ -->
        <view class="label-sheet">
          <!-- 4.2.1.1 名称 / 4.2.1.2 分子式 + 4.2.1.5 象形图 -->
          <view class="lb-head">
            <view class="lb-head-text">
              <text class="lb-name">{{ label.productName || '本档未登记化学品名称' }}</text>
              <text class="lb-en" v-if="label.productEnglishName">{{ label.productEnglishName }}</text>
              <text class="lb-meta" v-if="label.molecularFormula">分子式 {{ label.molecularFormula }}</text>
              <text class="lb-meta" v-if="label.casNumber">CAS {{ label.casNumber }}</text>
            </view>
            <!-- 象形图：只用后端返回的 pictograms（规则引擎 v9 产出，含配套性保护） -->
            <view class="lb-pictos" v-if="pictograms.length">
              <view class="lb-picto" v-for="p in pictograms" :key="p.code">
                <image class="lb-picto-img" :src="p.src" mode="aspectFit"></image>
                <text class="lb-picto-n">{{ p.name }}</text>
              </view>
            </view>
          </view>

          <!-- 4.2.2 警示词 -->
          <view class="lb-signal" v-if="signalText">
            <text class="lb-signal-t" :class="signalClass">{{ signalText }}</text>
          </view>

          <!-- 4.2.3 危险性说明 -->
          <view class="lb-block">
            <text class="lb-key">危险性说明</text>
            <text class="lb-val">{{ hazardText || '本档未登记危险性说明' }}</text>
          </view>

          <!-- 4.2.4 防范措施 -->
          <view class="lb-block" v-if="precautionText">
            <text class="lb-key">防范措施</text>
            <text class="lb-val">{{ precautionText }}</text>
          </view>

          <!-- 4.2.5 灭火 -->
          <view class="lb-block" v-if="fireText">
            <text class="lb-key">灭火</text>
            <text class="lb-val">{{ fireText }}</text>
          </view>

          <!-- 4.2.1.4 编号 -->
          <view class="lb-block" v-if="numberText">
            <text class="lb-key">编号</text>
            <text class="lb-val">{{ numberText }}</text>
          </view>

          <!-- 4.2.8 / 4.2.9 生产企业与应急咨询 -->
          <view class="lb-block">
            <text class="lb-key">生产企业</text>
            <text class="lb-val">{{ supplier.name || '本档未登记生产企业名称' }}</text>
            <text class="lb-val" v-if="supplier.address">{{ supplier.address }}</text>
            <text class="lb-val" v-if="supplier.zipCode">邮编 {{ supplier.zipCode }}</text>
            <text class="lb-val" v-if="supplier.phone">电话 {{ supplier.phone }}</text>
            <text class="lb-val" v-if="supplier.emergencyPhone">应急咨询电话 {{ supplier.emergencyPhone }}</text>
          </view>

          <!-- 4.2.7 提示语 + 二维码 -->
          <view class="lb-foot">
            <view class="lb-foot-text">
              <text class="lb-prompt">{{ label.msdsPrompt || '请向供应商索取安全技术说明书' }}</text>
              <text class="lb-src">{{ label.standardRef || 'GB 15258-2009' }}</text>
            </view>
            <image
              class="lb-qr"
              v-if="qrUrl"
              :src="qrUrl"
              mode="aspectFit"
              @error="onQrError"
            ></image>
          </view>
        </view>

        <!-- ============ 溯源信息 ============ -->
        <view class="sec-head"><text class="t">溯源</text><text class="l">TRACE</text></view>
        <view class="plate">
          <view class="ledger">
            <text class="k">要素来源</text>
            <text class="v">{{ sourceText }}</text>
          </view>
          <view class="ledger">
            <text class="k">规则版本</text>
            <text class="v">{{ label.ruleVersion || '未登记' }}</text>
          </view>
          <view class="ledger">
            <text class="k">置信度</text>
            <text class="v">{{ confidenceText }}</text>
          </view>
          <view class="ledger">
            <text class="k">人工确认</text>
            <text class="v" :class="{ blank: !label.confirmed }">{{ label.confirmed ? '已确认' : '未确认' }}</text>
          </view>
          <view class="ledger">
            <text class="k">标签尺寸</text>
            <text class="v">{{ sizeText }}</text>
          </view>
        </view>

        <view class="fig-cap">
          <text class="n">GB 15258-2009</text>
          <text>移动端只读预览 · 打印请在电脑端</text>
        </view>

        <view class="bottom-space"></view>
      </block>
    </view>
  </view>
</template>
<script>
import { getLabelPublicPreview, searchPublicMsds } from '@/api/msds/label'
import { requireLoginPage } from '@/utils/guard'
import config from '@/config'

const SIGNAL_TEXT = {
  danger: '危险',
  warning: '警告',
  // GB 15258-2009 §4.2.2 规定的第三档警示词（「危险」「警告」「注意」）
  notice: '注意',
  none: ''
}

export default {
  data() {
    return {
      statusBarHeight: 20,
      loading: false,
      chemicalId: '',
      label: null,
      errorMsg: '',
      qrUrl: '',
      keyword: '',
      searched: false,
      candidates: []
    }
  },
  computed: {
    compliance() {
      return (this.label && this.label.compliance) || { pass: false, missing: [], warnings: [], pending: [] }
    },
    // 是否存在真正阻断打印的法定要素缺失
    hasBlocking() {
      return (this.compliance.missing || []).some(m => m.blocking)
    },
    statusTitle() {
      if (this.compliance.pass) return '要素齐备'
      if (this.hasBlocking) return '要素缺失'
      return '待补录'
    },
    statusClass() {
      if (this.compliance.pass) return 'ok'
      if (this.hasBlocking) return 'bad'
      return 'pending'
    },
    signalText() {
      if (!this.label) return '';
      return SIGNAL_TEXT[this.label.signalWord || 'none'] || ''
    },
    signalClass() {
      return 'sig-' + (this.label && this.label.signalWord ? this.label.signalWord : 'none')
    },
    // 象形图：只认后端返回的 pictograms，路径映射到小程序本地官方 PNG 资源
    pictograms() {
      const list = (this.label && this.label.pictograms) || [];
      return list.slice(0, 2).map(p => ({
        code: p.code,
        name: p.name || '',
        src: '/static/images/ghs/' + p.code + '.png'
      }));
    },
    hazardText() {
      const list = (this.label && this.label.hazardStatements) || [];
      return list.join('；');
    },
    precautionText() {
      const p = (this.label && this.label.precautionary) || {};
      const seg = [];
      if (p.prevention && p.prevention.length) seg.push('预防：' + p.prevention.join('；'));
      if (p.response && p.response.length) seg.push('事故响应：' + p.response.join('；'));
      if (p.storage && p.storage.length) seg.push('安全储存：' + p.storage.join('；'));
      if (p.disposal && p.disposal.length) seg.push('废弃处置：' + p.disposal.join('；'));
      return seg.join(' ');
    },
    fireText() {
      const f = (this.label && this.label.fireFighting) || {};
      const seg = [];
      if (f.suitable) seg.push('适用：' + f.suitable);
      if (f.unsuitable) seg.push('禁用：' + f.unsuitable);
      return seg.join('　');
    },
    numberText() {
      const un = this.label && this.label.unNumber;
      const cn = this.label && this.label.cnNumber;
      const seg = [];
      if (un) {
        // 源数据的危险货物编号可能已带 UN 前缀，避免出现「UN No. UN 1830」
        seg.push(/^UN/i.test(un.trim()) ? un.trim() : 'UN No. ' + un);
      }
      if (cn) seg.push('CN No. ' + cn);
      return seg.join('　');
    },
    supplier() {
      // 清洗后端解析器残留的占位/管道符脏值（线上抽样存在 "| 供应商"、"名称： | 供应商地址"、"未提供"）
      const s = (this.label && this.label.supplier) || {};
      const clean = (v) => {
        if (v === null || v === undefined) return '';
        const t = String(v).trim();
        if (!t || t === '无资料' || t === '未提供' || t === '暂无' || t === '无') return '';
        if (t.indexOf('|') !== -1) return '';
        return t;
      };
      return {
        name: clean(s.name),
        address: clean(s.address),
        zipCode: clean(s.zipCode),
        phone: clean(s.phone),
        emergencyPhone: clean(s.emergencyPhone)
      };
    },
    sourceText() {
      const s = this.label && this.label.elementSource;
      if (s === 'MANUAL') return '人工确认要素';
      if (s === 'AUTO_RULE') return '规则引擎推导';
      return '未登记';
    },
    confidenceText() {
      const c = this.label && this.label.confidence;
      if (c === 'high') return '高';
      if (c === 'mid') return '中';
      if (c === 'low') return '低';
      return '未登记';
    },
    sizeText() {
      const l = this.label;
      if (!l || !l.labelWidthMm || !l.labelHeightMm) return '未登记';
      return l.labelWidthMm + ' mm × ' + l.labelHeightMm + ' mm';
    }
  },
  onLoad(options) {
    // 标签预览为登录后功能，页面级守卫防止绕过入口直达
    if (!requireLoginPage('标签预览')) return;
    const systemInfo = uni.getSystemInfoSync();
    this.statusBarHeight = systemInfo.statusBarHeight || 20;

    if (options.id) {
      this.chemicalId = options.id;
      this.loadLabel(options.id);
    }
  },
  methods: {
    onBack() {
      const pages = getCurrentPages();
      if (pages.length > 1) {
        uni.navigateBack();
      } else {
        uni.switchTab({ url: '/pages/index' });
      }
    },
    onSearch() {
      const kw = (this.keyword || '').trim();
      if (!kw) {
        uni.showToast({ title: '请输入化学品名称或 CAS 号', icon: 'none' });
        return;
      }
      this.searched = true;
      searchPublicMsds({ productName: kw, pageNum: 1, pageSize: 20 }).then(res => {
        this.candidates = (res && res.rows) || [];
      }).catch(() => {
        this.candidates = [];
      });
    },
    pick(item) {
      this.chemicalId = item.id;
      this.loadLabel(item.id);
    },
    loadLabel(id) {
      this.loading = true;
      this.errorMsg = '';
      getLabelPublicPreview(id).then(res => {
        const data = res && res.data;
        if (!data) {
          this.label = null;
          this.errorMsg = (res && res.msg) || '标签数据加载失败，请稍后重试';
          return;
        }
        this.label = data;
        // 二维码 URL 依赖 config.baseUrl —— 该值由 utils/request.js 探测后回填，
        // 所以必须在接口返回之后再拼，不能假设它一开始就有值。
        const base = (config.baseUrl || '').replace(/\/$/, '');
        this.qrUrl = base ? base + '/system/msds/label/public/qr/' + id + '.png' : '';
      }).catch(() => {
        // request.js 已对 500/网络异常弹过 toast；空态内保留可读原因与重试入口，避免提示消失后只剩一句空文案
        this.label = null;
        this.errorMsg = '标签数据加载失败，请检查网络或稍后重试';
      }).finally(() => {
        this.loading = false;
      });
    },
    retry() {
      if (this.chemicalId) {
        this.loadLabel(this.chemicalId);
      }
    },
    onQrError() {
      this.qrUrl = '';
    }
  }
}
</script>
<style lang="scss" scoped>
@import "@/static/scss/vars.scss";

.page-container {
  min-height: 100vh;
  position: relative;
  background-color: $paper;
}

.nav-bar {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  z-index: 100;
  background-color: rgba(245, 242, 234, 0.96);
  border-bottom: 1px solid $rule;
}
.nav-inner {
  height: 88rpx;
  padding: 0 30rpx;
  display: flex;
  align-items: center;
}
.nav-back { padding-right: 16rpx; }
.nav-titles { display: flex; flex-direction: column; }
.nav-title {
  font-family: $serif;
  font-size: 34rpx;
  font-weight: 600;
  letter-spacing: 4rpx;
  color: $ink;
  line-height: 1.2;
}
.nav-en {
  font-family: $mono;
  font-size: 17rpx;
  letter-spacing: 2rpx;
  color: $blue;
  margin-top: 6rpx;
}

.content {
  position: relative;
  z-index: 1;
  padding: 0 30rpx;
}

/* ---------------- 检索 / 候选 ---------------- */
.picker { padding-top: 24rpx; }
.search-box {
  display: flex;
  align-items: center;
  margin: 24rpx 0 8rpx;
  padding: 0 20rpx;
  background-color: $paper-2;
  border: 1px solid $rule;
  border-radius: $radius;
}
.search-input {
  flex: 1;
  min-width: 0;
  height: 84rpx;
  font-size: 28rpx;
  color: $ink;
  background-color: transparent;
  border: none;
}
.search-go { padding-left: 16rpx; }
.doc-list { margin-top: 16rpx; }
.doc {
  display: flex;
  align-items: center;
  padding: 22rpx 0;
  border-bottom: 1px solid $rule;
}
.doc .col { flex: 1; min-width: 0; }
.doc .nm {
  display: block;
  font-family: $serif;
  font-size: 30rpx;
  letter-spacing: 1rpx;
  color: $ink;
}
.doc .sub {
  display: block;
  margin-top: 8rpx;
  font-family: $mono;
  font-size: 20rpx;
  letter-spacing: 1rpx;
  color: $ink-3;
}

/* ---------------- 合规状态条 ---------------- */
.pass-card {
  margin-top: 24rpx;
  border: 1px solid $rule;
  background: $paper-2;
  border-radius: $radius;
  overflow: hidden;
}
.pass-card > .hd {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding: 16rpx 22rpx;
  background: $red;
  color: #FFFDF8;
}
.pass-card.ok > .hd { background: $blue; }
.pass-card.pending > .hd { background: $amber; }
.pass-card > .hd .t {
  font-family: $serif;
  font-size: 25rpx;
  font-weight: 700;
  letter-spacing: 4rpx;
}
.pass-card > .hd .e {
  font-family: $mono;
  font-size: 17rpx;
  letter-spacing: 3rpx;
  opacity: 0.85;
}
.pass-card > .bd { padding: 20rpx 22rpx 22rpx; }
.status-line {
  display: block;
  font-size: 25rpx;
  line-height: 1.7;
  color: $ink;
}
.status-line .hl { color: $red; font-weight: 600; }
.issue {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  margin-top: 14rpx;
  padding-top: 14rpx;
  border-top: 1px solid $rule;
}
.issue-el {
  font-family: $serif;
  font-size: 26rpx;
  color: $ink;
  margin-right: 12rpx;
}
.issue-cl {
  font-family: $mono;
  font-size: 19rpx;
  letter-spacing: 1rpx;
  color: $ink-3;
}
.issue-tag {
  font-family: $mono;
  font-size: 18rpx;
  color: $red;
  border: 1px solid rgba(178, 58, 50, 0.45);
  background: $red-10;
  border-radius: $radius;
  padding: 1rpx 8rpx;
  margin-left: 12rpx;
}
.issue-tag.pending {
  font-family: $mono;
  font-size: 18rpx;
  color: $amber;
  border: 1px solid rgba(168, 117, 43, 0.45);
  background: rgba(168, 117, 43, 0.10);
  border-radius: $radius;
  padding: 1rpx 8rpx;
  margin-left: 12rpx;
}
.issue-d {
  flex-basis: 100%;
  margin-top: 6rpx;
  font-size: 22rpx;
  line-height: 1.6;
  color: $ink-3;
}

/* ---------------- 标签本体：GB 黑白红框法规区（不套主题色） ---------------- */
.label-sheet {
  margin-top: 24rpx;
  padding: 24rpx 22rpx;
  background: #FFFFFF;
  border: 3rpx solid #1A1A1A;
  color: #000000;
}
.lb-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}
.lb-head-text { flex: 1; min-width: 0; }
.lb-name {
  display: block;
  font-family: $serif;
  font-size: 40rpx;
  font-weight: 700;
  line-height: 1.35;
  letter-spacing: 2rpx;
  color: #000000;
}
.lb-en {
  display: block;
  margin-top: 8rpx;
  font-family: $mono;
  font-size: 21rpx;
  letter-spacing: 1rpx;
  color: #333333;
}
.lb-meta {
  display: block;
  margin-top: 8rpx;
  font-family: $mono;
  font-size: 21rpx;
  color: #333333;
}
.lb-pictos {
  flex: 0 0 auto;
  display: flex;
  margin-left: 20rpx;
}
.lb-picto {
  width: 118rpx;
  margin-left: 12rpx;
  text-align: center;
}
.lb-picto-img { width: 118rpx; height: 118rpx; }
.lb-picto-n {
  display: block;
  margin-top: 4rpx;
  font-family: $mono;
  font-size: 17rpx;
  color: #333333;
}
.lb-signal {
  margin-top: 18rpx;
  text-align: center;
}
.lb-signal-t {
  font-family: $serif;
  font-size: 38rpx;
  font-weight: 700;
  letter-spacing: 8rpx;
}
.sig-danger { color: #C00000; }
.sig-warning { color: #C00000; }
.sig-notice { color: #000000; }

.lb-block {
  margin-top: 18rpx;
  padding-top: 14rpx;
  border-top: 1rpx solid #1A1A1A;
}
.lb-key {
  display: block;
  font-family: $serif;
  font-size: 24rpx;
  font-weight: 700;
  letter-spacing: 2rpx;
  color: #000000;
}
.lb-val {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  line-height: 1.65;
  color: #000000;
}

.lb-foot {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-top: 18rpx;
  padding-top: 14rpx;
  border-top: 1rpx solid #1A1A1A;
}
.lb-foot-text { flex: 1; min-width: 0; }
.lb-prompt {
  display: block;
  font-size: 23rpx;
  line-height: 1.6;
  color: #000000;
}
.lb-src {
  display: block;
  margin-top: 8rpx;
  font-family: $mono;
  font-size: 19rpx;
  letter-spacing: 1rpx;
  color: #333333;
}
.lb-qr { width: 150rpx; height: 150rpx; margin-left: 18rpx; flex: 0 0 auto; }

.bottom-space { height: calc(120rpx + env(safe-area-inset-bottom)); }

/* ---------------- 错误空态 / 重试 ---------------- */
.empty-detail {
  margin: -36rpx 48rpx 0;
  text-align: center;
  font-size: 22rpx;
  line-height: 1.7;
  color: $ink-3;
}
.retry-btn {
  width: 240rpx;
  margin: 44rpx auto 0;
  padding: 18rpx 0;
  text-align: center;
  font-size: 26rpx;
  letter-spacing: 4rpx;
  color: #FFFDF8;
  background: $blue;
  border-radius: $radius;
}
.retry-btn:active { opacity: 0.85; }
</style>
