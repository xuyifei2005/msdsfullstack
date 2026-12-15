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
          <text class="nav-title">化学品详情</text>
          <text class="nav-en">SAFETY DATA SHEET</text>
        </view>
      </view>
    </view>

    <!-- 占位符，防止内容被导航栏遮挡 -->
    <view :style="{ height: (44 + statusBarHeight) + 'px' }"></view>

    <!-- 主内容区域 -->
    <view class="content" v-if="loading">
      <view class="loading-container">
        <uni-load-more status="loading" :content-text="{contentrefresh: '正在调取档案...'}"></uni-load-more>
      </view>
    </view>

    <view class="content" v-else>
      <!-- ============ 档案封面 ============ -->
      <view class="cover">
        <view class="cover-hd">
          <text class="cover-hd-cn">安全技术说明书</text>
          <text class="cover-hd-en">SAFETY DATA SHEET</text>
        </view>

        <view class="cover-bd">
          <view class="cover-chips" v-if="chemical.dangerLevel || chemical.tags.length > 0">
            <text class="chip chip-red" v-if="chemical.dangerLevel">{{ chemical.dangerLevel }}</text>
            <text class="chip" v-for="(tag, index) in chemical.tags" :key="index">{{ tag }}</text>
          </view>

          <text class="cover-name">{{ chemical.name || '未命名化学品' }}</text>
          <text class="cover-en" v-if="chemical.englishName">{{ chemical.englishName }}</text>

          <view class="cover-meta">
            <view class="cm" @click="handleCopyCas">
              <text class="cm-k">CAS</text>
              <text class="cm-v">{{ chemical.cas || '未登记' }}</text>
              <uni-icons type="compose" color="#B3AC9C" size="12" style="margin-left: 8px;"></uni-icons>
            </view>
            <view class="cm" v-if="chemical.formula">
              <text class="cm-k">分子式</text>
              <text class="cm-v">{{ chemical.formula }}</text>
            </view>
          </view>
        </view>

        <!-- 危险性提示：朱红语义 -->
        <view class="cover-strip" v-if="dangerTip">
          <text class="strip-tag">危险性</text>
          <text class="strip-txt">{{ dangerTip }}</text>
        </view>
      </view>

      <!-- ============ 快捷操作 ============ -->
      <view class="acts">
        <view class="act" :class="{ on: isFavorited }" @click="onFavorite">
          <uni-icons :type="isFavorited ? 'heart-filled' : 'heart'" :color="isFavorited ? '#B23A32' : '#4A463D'" size="20"></uni-icons>
          <text class="act-t">{{ isFavorited ? '已收藏' : '收藏' }}</text>
          <!-- 微信小程序分享按钮遮罩 -->
          <!-- #ifdef MP-WEIXIN -->
          <button open-type="share" class="share-btn-overlay"></button>
          <!-- #endif -->
        </view>
        <view class="act" @click="onShare">
          <uni-icons type="redo" color="#4A463D" size="20"></uni-icons>
          <text class="act-t">分享</text>
          <!-- #ifdef MP-WEIXIN -->
          <button open-type="share" class="share-btn-overlay"></button>
          <!-- #endif -->
        </view>
        <view class="act" @click="onQRCode">
          <uni-icons type="scan" color="#4A463D" size="20"></uni-icons>
          <text class="act-t">二维码</text>
        </view>
        <!-- 危化品标签：只读预览，法定要素与 PC 端打印工作台同源 -->
        <view class="act" @click="onLabel">
          <uni-icons type="paperplane" color="#4A463D" size="20"></uni-icons>
          <text class="act-t">标签</text>
        </view>
        <!-- 配伍禁忌：以本化学品预填清单 -->
        <view class="act" @click="onCompat">
          <uni-icons type="fire" color="#4A463D" size="20"></uni-icons>
          <text class="act-t">配伍</text>
        </view>
        <!-- 库位查询：查本化学品的真实存放位置 -->
        <view class="act" @click="onLocate">
          <uni-icons type="location" color="#4A463D" size="20"></uni-icons>
          <text class="act-t">库位</text>
        </view>
      </view>

      <!-- 二维码弹窗 -->
      <uni-popup ref="qrPopup" type="center">
        <view class="qr">
          <text class="qr-t">化学品二维码</text>
          <image v-if="qrCodeUrl" class="qr-img" :src="qrCodeUrl" mode="aspectFit" @error="onQrCodeError"></image>
          <text v-else class="qr-fallback">二维码暂不可用，请稍后重试或使用标签页二维码</text>
          <text class="qr-name">{{ chemical.name }}</text>
          <text class="qr-cas">CAS {{ chemical.cas || '未登记' }}</text>
          <view class="qr-btn" @click="closeQRCode"><text>关闭</text></view>
        </view>
      </uni-popup>

      <!-- ============ 01 基本信息 ============ -->
      <view class="arc">
        <view class="arc-hd">
          <text class="arc-n">01</text>
          <text class="arc-t">基本信息</text>
          <text class="arc-l">BASIC</text>
        </view>
        <view class="arc-bd">
          <view class="row" v-for="(item, index) in basicInfo" :key="index">
            <text class="row-k">{{ item.label }}</text>
            <view class="row-v" @click="handleCopyItem(item)">
              <text class="row-vt">{{ item.value }}</text>
              <uni-icons v-if="item.copy" type="compose" color="#B3AC9C" size="13" style="margin-left: 8px;"></uni-icons>
            </view>
          </view>
        </view>
      </view>

      <!-- ============ 02 理化特性 ============ -->
      <view class="arc" v-if="physicalProps.length > 0">
        <view class="arc-hd">
          <text class="arc-n">02</text>
          <text class="arc-t">理化特性</text>
          <text class="arc-l">PHYSICAL</text>
        </view>
        <view class="arc-bd">
          <view class="row" v-for="(item, index) in physicalProps" :key="index">
            <text class="row-k">{{ item.label }}</text>
            <text class="row-v row-vt" :class="{ 'row-v-long': (item.value || '').length > 14 }">{{ item.value }}</text>
          </view>
        </view>
      </view>

      <!-- ============ 03 危险性信息 ============ -->
      <view class="arc" v-if="hazardDetail || hazardInfo.length > 0 || chemical.tags.length > 0">
        <view class="arc-hd">
          <text class="arc-n">03</text>
          <text class="arc-t">危险性信息</text>
          <text class="arc-l">GHS HAZARD</text>
        </view>
        <view class="arc-bd">
<!-- 分类条：GHS 象形图 + 警示词 + 监管名录标签 -->
          <view class="hz-class">
            <view class="ghs-row" v-if="ghsIcons.length > 0">
              <view class="ghs" v-for="(icon, index) in ghsIcons" :key="index">
                <view class="ghs-dia">
                  <view class="ghs-in">
                    <uni-icons :type="icon.type" color="#B23A32" size="24"></uni-icons>
                  </view>
                </view>
                <text class="ghs-l">{{ icon.label }}</text>
                <text class="ghs-c">{{ icon.code }}</text>
              </view>
            </view>

            <view class="hz-meta">
              <text class="wbadge" v-if="hazardDetail && hazardDetail.warningWord">{{ hazardDetail.warningWord }}</text>
              <text class="chip" v-for="(tag, index) in chemical.tags" :key="'t' + index">{{ tag }}</text>
            </view>
          </view>

          <!-- 紧急情况概述 -->
          <view class="emg" v-if="hazardDetail && hazardDetail.emergencyOverview">
            <view class="emg-hd">
              <uni-icons type="sound-filled" color="#B23A32" size="15"></uni-icons>
              <text class="emg-t">紧急情况概述</text>
            </view>
            <text class="emg-v">{{ hazardDetail.emergencyOverview }}</text>
          </view>

          <view class="kv" v-if="hazardDetail && hazardDetail.hazardCategory">
            <text class="kv-k">危险性类别</text>
            <text class="kv-v">{{ hazardDetail.hazardCategory }}</text>
          </view>
          <view class="kv" v-if="hazardDetail && hazardDetail.healthHazards">
            <text class="kv-k">健康危害</text>
            <text class="kv-v">{{ hazardDetail.healthHazards }}</text>
          </view>
          <view class="kv" v-if="hazardDetail && hazardDetail.environmentalHazards">
            <text class="kv-k">环境危害</text>
            <text class="kv-v">{{ hazardDetail.environmentalHazards }}</text>
          </view>
          <view class="kv" v-if="hazardDetail && hazardDetail.fireExplosionHazards">
            <text class="kv-k">燃爆危险</text>
            <text class="kv-v">{{ hazardDetail.fireExplosionHazards }}</text>
          </view>
          <view class="kv" v-if="hazardDetail && hazardDetail.preventionMeasures">
            <text class="kv-k">预防措施</text>
            <text class="kv-v">{{ hazardDetail.preventionMeasures }}</text>
          </view>

          <!-- 无结构化详情时的兼容列表 -->
          <block v-if="!hazardDetail && hazardInfo.length > 0">
            <view class="row" v-for="(item, index) in hazardInfo" :key="index">
              <text class="row-k">{{ item.label }}</text>
              <text class="row-v row-vt">{{ item.value }}</text>
            </view>
          </block>
        </view>
      </view>

      <!-- ============ 04 健康危害 ============ -->
      <view class="arc" v-if="healthHazards.length > 0">
        <view class="arc-hd">
          <text class="arc-n">04</text>
          <text class="arc-t">健康危害</text>
          <text class="arc-l">HEALTH</text>
        </view>
        <view class="arc-bd">
          <view class="hz-item" v-for="(item, index) in healthHazards" :key="index">
            <uni-icons :type="item.icon" color="#B23A32" size="16"></uni-icons>
            <text class="hz-txt"><text class="hz-type">{{ item.type }}：</text>{{ item.desc }}</text>
          </view>
        </view>
      </view>

      <!-- ============ 05 急救措施 ============ -->
      <view class="arc" v-if="firstAid.length > 0">
        <view class="arc-hd">
          <text class="arc-n">05</text>
          <text class="arc-t">急救措施</text>
          <text class="arc-l">FIRST AID</text>
        </view>
        <view class="arc-bd">
          <view class="aid-grid">
            <view class="aid" v-for="(item, index) in firstAid" :key="index">
              <view class="aid-hd">
                <text class="aid-t">{{ item.type }}</text>
                <uni-icons :type="item.icon" color="#B23A32" size="15"></uni-icons>
              </view>
              <text class="aid-d">{{ item.desc }}</text>
            </view>
          </view>

          <!-- 对医生的提示 -->
          <view class="advice" v-if="doctorAdvice.length > 0">
            <view class="advice-hd">
              <uni-icons type="person-filled" color="#1B4F8C" size="15"></uni-icons>
              <text class="advice-t">对医生的提示</text>
              <text class="advice-l">PHYSICIAN</text>
            </view>
            <view class="advice-li" v-for="(item, index) in doctorAdvice" :key="index">
              <view class="advice-dot"></view>
              <text class="advice-txt">{{ item }}</text>
            </view>
          </view>
          <view class="empty" v-else>本档未登记「对医生的提示」</view>
        </view>
      </view>

      <!-- ============ 06 防护措施 ============ -->
      <view class="arc" v-if="exposureControl || handlingStorage">
        <view class="arc-hd">
          <text class="arc-n">06</text>
          <text class="arc-t">防护措施</text>
          <text class="arc-l">PROTECTION</text>
        </view>
        <view class="arc-bd">
          <view class="kv-sec" v-if="exposureControl">
            <view class="kv-hd">
              <uni-icons type="person-filled" color="#1B4F8C" size="15"></uni-icons>
              <text class="kv-hd-t">个人防护设备</text>
            </view>
            <view class="kv-li" v-if="exposureControl.respiratoryProtection">
              <view class="kv-dot"></view>
              <text class="kv-txt">{{ exposureControl.respiratoryProtection }}</text>
            </view>
            <view class="kv-li" v-if="exposureControl.eyeProtection">
              <view class="kv-dot"></view>
              <text class="kv-txt">{{ exposureControl.eyeProtection }}</text>
            </view>
            <view class="kv-li" v-if="exposureControl.bodyProtection">
              <view class="kv-dot"></view>
              <text class="kv-txt">{{ exposureControl.bodyProtection }}</text>
            </view>
            <view class="kv-li" v-if="exposureControl.handProtection">
              <view class="kv-dot"></view>
              <text class="kv-txt">{{ exposureControl.handProtection }}</text>
            </view>
          </view>

          <view class="kv-sec" v-if="handlingStorage">
            <view class="kv-hd">
              <uni-icons type="home-filled" color="#1B4F8C" size="15"></uni-icons>
              <text class="kv-hd-t">储存要求</text>
            </view>
            <view class="kv-li" v-if="handlingStorage.storagePrecautions">
              <view class="kv-dot"></view>
              <text class="kv-txt">{{ handlingStorage.storagePrecautions }}</text>
            </view>
            <view class="kv-li" v-if="handlingStorage.optimalTemperature">
              <view class="kv-dot"></view>
              <text class="kv-txt">最佳储存温度：{{ handlingStorage.optimalTemperature }}</text>
            </view>
          </view>
        </view>
      </view>

      <!-- ============ 07 供应商信息 ============ -->
      <view class="arc" v-if="supplierInfo && supplierInfo.name">
        <view class="arc-hd">
          <text class="arc-n">07</text>
          <text class="arc-t">供应商信息</text>
          <text class="arc-l">SUPPLIER</text>
        </view>
        <view class="arc-bd">
          <view class="sup">
            <view class="sup-main">
              <view class="sup-logo"><text>{{ supplierInfo.name.substring(0, 2) }}</text></view>
              <view class="sup-txt">
                <text class="sup-name">{{ supplierInfo.name }}</text>
                <text class="sup-phone" v-if="supplierInfo.phone">电话 {{ supplierInfo.phone }}</text>
              </view>
              <view class="sup-call" v-if="supplierInfo.phone" @click="handleCallSupplier">
                <text>拨打</text>
              </view>
            </view>

            <view class="sup-grid">
              <view class="sup-cell">
                <text class="sup-k">产品编号</text>
                <text class="sup-v">{{ supplierInfo.code || '未登记' }}</text>
              </view>
              <view class="sup-cell">
                <text class="sup-k">生效日期</text>
                <text class="sup-v">{{ supplierInfo.effectiveDate || '未登记' }}</text>
              </view>
              <view class="sup-cell wide">
                <text class="sup-k">地址</text>
                <text class="sup-v">{{ supplierInfo.address || '未登记' }}</text>
              </view>
            </view>
          </view>
        </view>
      </view>

      <!-- ============ 08 泄漏应急处理 ============ -->
      <view class="arc" v-if="leakResponse.length > 0">
        <view class="arc-hd">
          <text class="arc-n">08</text>
          <text class="arc-t">泄漏应急处理</text>
          <text class="arc-l">SPILL RESPONSE</text>
        </view>
        <view class="arc-bd">
          <view class="row" v-for="(item, index) in leakResponse" :key="index">
            <text class="row-k">{{ item.label }}</text>
            <text class="row-v row-vt">{{ item.value }}</text>
          </view>
        </view>
      </view>

      <!-- ============ 09 储存运输 ============ -->
      <view class="arc" v-if="storageInfo.length > 0">
        <view class="arc-hd">
          <text class="arc-n">09</text>
          <text class="arc-t">储存运输</text>
          <text class="arc-l">STORAGE</text>
        </view>
        <view class="arc-bd">
          <view class="row" v-for="(item, index) in storageInfo" :key="index">
            <text class="row-k">{{ item.label }}</text>
            <text class="row-v row-vt">{{ item.value }}</text>
          </view>
        </view>
      </view>

      <!-- ============ 下载（首版暂隐藏：小程序端导出接口待按登录/会员权限补齐，避免普通用户点击后 403） ============ -->
      <view class="dl" v-if="false" @click="onDownload">
        <uni-icons type="download" color="#F7F4EC" size="18"></uni-icons>
        <text>下载 MSDS 文档</text>
      </view>

      <!-- ============ 最新收录 ============ -->
      <view class="arc" v-if="relatedProducts.length > 0">
        <view class="arc-hd">
          <text class="arc-n">10</text>
          <text class="arc-t">最新收录</text>
          <text class="arc-l">NEWEST</text>
        </view>
        <view class="arc-bd arc-bd-tight">
          <view class="rel" v-for="(item, index) in relatedProducts" :key="index" @click="handleRelatedClick(item)">
            <view class="rel-ic"><text>{{ item.productName ? item.productName.substring(0, 1) : '化' }}</text></view>
            <view class="rel-txt">
              <text class="rel-name">{{ item.productName }}</text>
              <text class="rel-cas">CAS {{ item.casNumber || '未登记' }}</text>
            </view>
            <uni-icons type="right" color="#C7BFA9" size="14"></uni-icons>
          </view>
        </view>
      </view>

      <!-- 底部留白，防止内容被底部安全区遮挡 -->
      <view class="safe-area-bottom"></view>
    </view>
  </view>
</template>

<script>
import {
  publicGetMsds,
  publicListMsds,
  publicGetFirstAidByMsdsId,
  publicGetComponentByMsdsId,
  publicGetLeakResponseByMsdsId,
  publicGetPhysicalChemicalByMsdsId,
  publicGetHazardByMsdsId,
  publicGetExposureControlByMsdsId,
  publicGetHandlingStorageByMsdsId
} from '@/api/msds/msds'
import { getToken } from '@/utils/auth'
import { requireLogin } from '@/utils/guard'
import config from '@/config'

export default {
  data() {
    return {
      statusBarHeight: 20,
      loading: true,
      isFavorited: false,
      isNameExpanded: false,
      chemical: {
        id: '',
        name: '',
        englishName: '',
        formula: '',
        molecularWeight: '',
        cas: '',
        dangerLevel: '',
        tags: [],
        filePath: ''
      },
      qrCodeUrl: '',
      physicalProps: [],
      basicInfo: [],
      hazardInfo: [],
      hazardDetail: null,
      doctorAdvice: [],
      exposureControl: null,
      handlingStorage: null,
      supplierInfo: null,
      healthHazards: [],
      firstAid: [],
      leakResponse: [],
      storageInfo: [],
      relatedProducts: []
    }
  },
  onLoad(options) {
    const systemInfo = uni.getSystemInfoSync();
    this.statusBarHeight = systemInfo.statusBarHeight || 20;

    if (options.id) {
      this.chemical.id = options.id;
      this.fetchData(options.id);
    } else if (options.name || options.cas) {
      this.chemical.name = options.name || '';
      this.chemical.cas = options.cas || '';
      this.loading = false;
    } else {
      this.loading = false;
    }
  },
  // 分享到好友（未登录时分享落地页并引导注册）
  onShareAppMessage(res) {
    if (!getToken()) {
      return {
        title: '试剂簿 · 注册后可收藏与查阅完整化学品安全技术说明书',
        path: '/pages/index',
        imageUrl: '/static/share/share-card.png'
      }
    }
    return {
      title: `试剂簿 · ${this.chemical.name} 安全技术说明书`,
      path: `/pages/detail/index?id=${this.chemical.id}`,
      imageUrl: '/static/share/share-card.png'
    }
  },
  // 分享到朋友圈
  onShareTimeline(res) {
    return {
      title: `试剂簿 · ${this.chemical.name} 安全技术说明书`,
      query: `id=${this.chemical.id}`,
      imageUrl: '/static/share/share-card.png'
    }
  },
  computed: {
    // 封面上的危险性提示语：只取接口真实字段
    dangerTip() {
      const word = (this.hazardDetail && this.hazardDetail.warningWord) || '';
      const cat = (this.hazardDetail && this.hazardDetail.hazardCategory) || this.chemical.dangerLevel || '';
      if (word && cat) return `${word} · ${cat}`;
      return word || cat || '';
    },
    // GHS 象形图：只依据 GHS 分类字段判定（危险性类别 / 警示词），
    // 长段落描述与监管名录标签都不参与判定，避免把「本品可燃」之类的描述误判成易燃象形图
    ghsIcons() {
      const icons = [];
      const text = [
        (this.hazardDetail && this.hazardDetail.hazardCategory) || '',
        (this.hazardDetail && this.hazardDetail.warningWord) || '',
        this.chemical.dangerLevel || ''
      ].join(' ');

      const has = (label) => icons.some(i => i.label === label);

      if (text.includes('爆炸')) {
        icons.push({ code: 'GHS01', label: '爆炸物', type: 'fire-filled' });
      }
      if (!has('易燃') && (text.includes('易燃') || text.includes('可燃') || text.includes('自燃'))) {
        icons.push({ code: 'GHS02', label: '易燃', type: 'fire-filled' });
      }
      if (!has('氧化性') && (text.includes('氧化') || text.includes('第5.1类'))) {
        icons.push({ code: 'GHS03', label: '氧化性', type: 'fire-filled' });
      }
      if (!has('腐蚀') && (text.includes('腐蚀') || text.includes('第8类'))) {
        icons.push({ code: 'GHS05', label: '腐蚀', type: 'trash' });
      }
      if (!has('急性毒性') && (text.includes('剧毒') || text.includes('急性') || text.includes('毒害') || text.includes('毒性') || text.includes('致死'))) {
        icons.push({ code: 'GHS06', label: '急性毒性', type: 'close' });
      }
      if (!has('健康危害') && (text.includes('刺激') || text.includes('过敏') || text.includes('麻醉') || text.includes('健康危害'))) {
        icons.push({ code: 'GHS08', label: '健康危害', type: 'info-filled' });
      }
      if (!has('环境危害') && (text.includes('环境') || text.includes('水生') || text.includes('危险物质') || text.includes('第9类'))) {
        icons.push({ code: 'GHS09', label: '环境危害', type: 'image-filled' });
      }
      if (icons.length === 0 && (text.includes('危险') || text.includes('警告'))) {
        icons.push({ code: 'GHS00', label: '警告', type: 'info-filled' });
      }
      return icons;
    }
  },
  methods: {
    toggleName() {
      this.isNameExpanded = !this.isNameExpanded;
    },
    handleCopyItem(item) {
      if (item && item.copy) {
        this.copyText(item.value, item.label);
      }
    },
    handleCopyCas() {
      this.copyText(this.chemical.cas, 'CAS号');
    },
    copyText(text, label) {
      if (!text || text === '-') return;
      uni.setClipboardData({
        data: text,
        success: () => {
          uni.showToast({
            title: `${label}已复制`,
            icon: 'none'
          });
        }
      });
    },
    async fetchData(id) {
      this.loading = true;
      this.fetchRelatedProducts(id);

      try {
        // 1. 主档信息
        const mainRes = await publicGetMsds(id);
        const data = mainRes.data;

        this.chemical.name = data.productName;
        this.chemical.englishName = data.productEnglishName;
        this.chemical.cas = data.casNumber;
        // 分子式：主表已回填（来源理化特性表/成分表），成分表仅作兜底
        this.chemical.formula = data.molecularFormula || '';
        this.chemical.molecularWeight = data.molecularWeight || '';
        // 危险等级：真实来源 msds_hazard.hazard_category（如「第6.1类毒害品」）
        this.chemical.dangerLevel = data.hazardCategory || '';
        this.chemical.filePath = data.filePath || '';

        // 监管分类标签：真实来源 msds_chemical_category_tag × 监管名录
        this.chemical.tags = (data.categoryNames || '')
          .split(',')
          .map(s => s.trim())
          .filter(Boolean);
        this.chemical.tags = [...new Set(this.chemical.tags)];

        this.checkFavoriteStatus();
        this.recordHistory(id);

        // 清洗解析器残留的占位/管道符脏值（线上抽样 30 条中 29 条为"无资料"、1 条为"| 供应商"）
        const cleanField = (v) => {
          if (v === null || v === undefined) return '';
          const s = String(v).trim();
          if (!s || s === '无资料' || s === '未提供' || s === '暂无' || s === '无') return '';
          if (s.indexOf('|') !== -1) return '';
          return s;
        };

        this.basicInfo = [
          { label: '中文名称', value: data.productName, copy: true },
          { label: '英文名称', value: data.productEnglishName || '-', copy: true },
          { label: 'CAS号', value: data.casNumber || '-', copy: true },
          { label: '分子式', value: data.molecularFormula || '-' },
          { label: '分子量', value: data.molecularWeight || '-' },
          { label: '供应商', value: cleanField(data.supplierName) || cleanField(data.companyName) || '-' },
          { label: '联系电话', value: cleanField(data.emergencyPhone) || cleanField(data.supplierPhone) || '-', copy: true }
        ];

        // 供应商信息：供应商优先，其次公司信息；无真实名称时不渲染卡片，避免展示"无资料 / | 供应商"
        const sName = cleanField(data.supplierName) || cleanField(data.companyName);
        const sPhone = cleanField(data.supplierPhone) || cleanField(data.emergencyPhone) || cleanField(data.contactPhone);
        const sAddress = cleanField(data.supplierAddress) || cleanField(data.companyAddress);

        if (sName) {
          this.supplierInfo = {
            name: sName,
            phone: sPhone,
            address: sAddress,
            code: cleanField(data.productCode) || cleanField(data.msdsCode),
            effectiveDate: cleanField(data.effectiveDate)
          };
        } else {
          this.supplierInfo = null;
        }

        // 2. 成分（分子式）
        try {
          const compRes = await publicGetComponentByMsdsId(id);
          if (compRes.data && compRes.data.length > 0) {
            if (!this.chemical.formula) {
              this.chemical.formula = compRes.data[0].molecularFormula || '';
            }
            this.basicInfo.push({
              label: '主要成分',
              value: compRes.data.map(c => c.componentName).join(', ')
            });
          }
        } catch (e) { console.error(e); }

        // 3. 急救措施
        try {
          const firstAidRes = await publicGetFirstAidByMsdsId(id);
          if (firstAidRes.data) {
            let fa = firstAidRes.data;
            if (Array.isArray(fa)) fa = fa[0];

            if (fa) {
              this.firstAid = [
                { type: '吸入', desc: fa.inhalation || '无资料', icon: 'cloud-upload-filled' },
                { type: '皮肤接触', desc: fa.skinContact || '无资料', icon: 'hand-up-filled' },
                { type: '眼睛接触', desc: fa.eyeContact || '无资料', icon: 'eye-filled' },
                { type: '误食', desc: fa.ingestion || '无资料', icon: 'chat-filled' }
              ];

              // 对医生的提示：只取接口登记内容，不填默认医学结论
              const advice = [];
              if (fa.symptomsEffects) advice.push(fa.symptomsEffects);
              if (fa.immediateMedicalAttention) advice.push(fa.immediateMedicalAttention);
              if (fa.antidoteTreatment) advice.push(fa.antidoteTreatment);
              if (fa.generalNotes) advice.push(fa.generalNotes);
              this.doctorAdvice = advice;
            }
          }
        } catch (e) { console.error(e); }

        // 4. 泄漏应急
        try {
          const leakRes = await publicGetLeakResponseByMsdsId(id);
          if (leakRes.data) {
            let lr = leakRes.data;
            if (Array.isArray(lr)) lr = lr[0];

            if (lr) {
              this.leakResponse = [
                { label: '应急处理', value: lr.emergencyAction || '无资料' },
                { label: '消除方法', value: lr.disposalMethod || '无资料' },
                { label: '注意事项', value: lr.precaution || '无资料' }
              ];
            }
          }
        } catch (e) { console.error(e); }

        // 5. 理化特性
        try {
          const physRes = await publicGetPhysicalChemicalByMsdsId(id);
          if (physRes.data) {
            let phys = physRes.data;
            if (Array.isArray(phys)) phys = phys[0];

            if (phys) {
              const props = [];
              if (phys.appearance) props.push({ label: '外观与性状', value: phys.appearance });
              if (phys.odor) props.push({ label: '气味', value: phys.odor });
              if (phys.molecularWeight) props.push({ label: '相对分子质量', value: phys.molecularWeight });
              if (phys.meltingPoint) props.push({ label: '熔点(℃)', value: phys.meltingPoint });
              if (phys.boilingPoint) props.push({ label: '沸点(℃)', value: phys.boilingPoint });
              if (phys.flashPoint) props.push({ label: '闪点(℃)', value: phys.flashPoint });
              if (phys.relativeDensity) props.push({ label: '相对密度', value: phys.relativeDensity });
              if (phys.solubility) props.push({ label: '溶解性', value: phys.solubility });
              this.physicalProps = props;
            }
          }
        } catch (e) { console.error(e); }

        // 6. 危险性信息
        try {
          const hazRes = await publicGetHazardByMsdsId(id);
          if (hazRes.data) {
            let haz = hazRes.data;
            if (Array.isArray(haz)) haz = haz[0];

            if (haz) {
              this.hazardDetail = haz;

              const hInfo = [];
              if (haz.warningWord) hInfo.push({ label: '警示词', value: haz.warningWord });
              if (haz.hazardCategory) hInfo.push({ label: '危险性类别', value: haz.hazardCategory });
              if (haz.emergencyOverview) hInfo.push({ label: '紧急情况概述', value: haz.emergencyOverview });

              this.hazardInfo = hInfo;
            }
          }
        } catch (e) { console.error(e); }

        // 7. 防护措施与储存要求
        try {
          const expRes = await publicGetExposureControlByMsdsId(id);
          if (expRes.data) {
            let exp = expRes.data;
            if (Array.isArray(exp)) exp = exp[0];
            this.exposureControl = exp;
          }

          const storeRes = await publicGetHandlingStorageByMsdsId(id);
          if (storeRes.data) {
            let store = storeRes.data;
            if (Array.isArray(store)) store = store[0];
            this.handlingStorage = store;
          }
        } catch (e) { console.error(e); }

      } catch (error) {
        uni.showToast({ title: '获取详情失败', icon: 'none' });
        console.error(error);
      } finally {
        this.loading = false;
      }
    },
    onBack() {
      uni.navigateBack();
    },
    checkFavoriteStatus() {
      const id = this.chemical.id;
      const cas = this.chemical.cas;
      const favorites = uni.getStorageSync('MSDS_FAVORITES') || [];
      this.isFavorited = favorites.some(item => {
        const idMatch = item.id && id && String(item.id) === String(id);
        const casMatch = item.cas && cas && String(item.cas) === String(cas);
        return idMatch || casMatch;
      });
    },
    // 写入本地浏览历史（按 id 去重、最多 50 条），供「我的-浏览历史」读取
    recordHistory(id) {
      try {
        const list = uni.getStorageSync('MSDS_HISTORY') || [];
        const now = new Date();
        const pad = n => String(n).padStart(2, '0');
        const date = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
        const time = `${pad(now.getHours())}:${pad(now.getMinutes())}`;
        const idx = list.findIndex(it => String(it.id) === String(id));
        const prevCount = idx > -1 ? (list[idx].count || 1) : 0;
        const tagType = t => {
          if (t.indexOf('剧毒') > -1) return 'danger';
          if (t.indexOf('易制毒') > -1 || t.indexOf('易制爆') > -1) return 'warning';
          return 'info';
        };
        const record = {
          id: id,
          title: `${this.chemical.name || '未命名化学品'}${this.chemical.cas ? ' [' + this.chemical.cas + ']' : ''}`,
          subtitle: this.chemical.englishName || '',
          type: 'msds',
          tags: (this.chemical.tags || []).slice(0, 3).map(t => ({ text: t, type: tagType(t) })),
          time: time,
          date: date,
          count: prevCount + 1,
          isFavorite: this.isFavorited
        };
        if (idx > -1) list.splice(idx, 1);
        list.unshift(record);
        uni.setStorageSync('MSDS_HISTORY', list.slice(0, 50));
      } catch (e) {
        // 历史写入失败不影响正常浏览
      }
    },
    onFavorite() {
      // 游客仅可浏览，收藏需登录
      if (!requireLogin('收藏 MSDS 文档')) return;
      this.checkFavoriteStatus();

      if (this.isFavorited) {
        uni.showToast({ title: '您已收藏', icon: 'none' });
        return;
      }

      const favorites = uni.getStorageSync('MSDS_FAVORITES') || [];
      const id = this.chemical.id || this.chemical.cas;

      const exists = favorites.some(item =>
        (item.id && String(item.id) === String(id)) ||
        (item.cas && this.chemical.cas && String(item.cas) === String(this.chemical.cas))
      );

      if (exists) {
        this.isFavorited = true;
        uni.showToast({ title: '您已收藏', icon: 'none' });
        return;
      }

      favorites.unshift({
        id: id,
        name: this.chemical.name,
        englishName: this.chemical.englishName || '',
        cas: this.chemical.cas,
        tags: this.chemical.tags || [],
        addTime: Date.now()
      });
      this.isFavorited = true;
      uni.showToast({ title: '已收藏', icon: 'success' });
      uni.setStorageSync('MSDS_FAVORITES', favorites);
    },
    onDownload() {
      if (!this.chemical.id) return;
      // 游客不可下载，必须登录
      if (!requireLogin('下载 MSDS 文档')) return;

      uni.showLoading({ title: '生成中...' });

      // #ifdef MP-WEIXIN
      uni.request({
        url: config.baseUrl + '/system/msds/exportPdf?id=' + this.chemical.id,
        method: 'POST',
        header: {
          'Authorization': 'Bearer ' + getToken(),
          'Content-Type': 'application/x-www-form-urlencoded'
        },
        responseType: 'arraybuffer',
        timeout: 60000,
        success: (res) => {
          if (res.statusCode !== 200 || !res.data) {
            uni.showToast({ title: '导出失败，请稍后重试', icon: 'none' });
            return;
          }
          const filePath = (wx.env.USER_DATA_PATH || '') + '/msds_' + this.chemical.id + '.pdf';
          wx.getFileSystemManager().writeFile({
            filePath: filePath,
            data: res.data,
            success: () => {
              wx.openDocument({
                filePath: filePath,
                fileType: 'pdf',
                showMenu: true,
                success: () => {},
                fail: () => uni.showToast({ title: '无法打开文档', icon: 'none' })
              });
            },
            fail: () => uni.showToast({ title: '保存文件失败', icon: 'none' })
          });
        },
        fail: () => {
          uni.showToast({ title: '下载请求失败', icon: 'none' });
        },
        complete: () => {
          uni.hideLoading();
        }
      });
      // #endif

      // #ifndef MP-WEIXIN
      uni.hideLoading();
      uni.showToast({ title: '请在微信小程序中使用下载功能', icon: 'none' });
      // #endif
    },
    onShare() {
      // 分享需登录（微信小程序内由 onShareAppMessage 兜底引导）
      if (!requireLogin('分享 MSDS 文档')) return;
      // #ifdef APP-PLUS
      uni.share({
        provider: 'weixin',
        scene: 'WXSceneSession',
        type: 0,
        href: `https://aqzk.cn/h5/#/pages/detail/index?id=${this.chemical.id}`,
        title: `试剂簿 · ${this.chemical.name} 安全技术说明书`,
        summary: `CAS: ${this.chemical.cas}`,
        imageUrl: '/static/share/share-card.png',
        success: function (res) {
          console.log('success:' + JSON.stringify(res));
        },
        fail: function (err) {
          console.log('fail:' + JSON.stringify(err));
        }
      });
      // #endif
    },
    // 跳转危化品标签只读预览页（移动端不提供编辑/打印，打印在电脑端工作台）
    onLabel() {
      if (!requireLogin('标签预览')) return;
      if (!this.chemical.id) {
        uni.showToast({ title: '缺少化学品标识', icon: 'none' });
        return;
      }
      uni.navigateTo({
        url: '/pages/label/preview?id=' + this.chemical.id,
        fail: () => uni.showToast({ title: '标签页面暂不可用', icon: 'none' })
      });
    },
    // 配伍禁忌：带当前化学品名预填到分析页，可继续添加其他物质
    onCompat() {
      if (!requireLogin('配伍禁忌分析')) return;
      const name = this.chemical.name || '';
      const cas = this.chemical.cas || '';
      if (!name) {
        uni.showToast({ title: '缺少化学品名称', icon: 'none' });
        return;
      }
      uni.setStorageSync('compat_prefill', { name: name, cas: cas });
      uni.navigateTo({
        url: '/pages/compatibility/index',
        fail: () => uni.showToast({ title: '配伍页面暂不可用', icon: 'none' })
      });
    },
    // 库位查询：查本化学品在真实台账中的存放位置
    onLocate() {
      if (!requireLogin('库位查询')) return;
      const id = this.chemical && this.chemical.id;
      if (!id) {
        uni.showToast({ title: '缺少化学品ID', icon: 'none' });
        return;
      }
      uni.navigateTo({
        url: '/pages/compatibility/locate?msdsId=' + id,
        fail: () => uni.showToast({ title: '库位页面暂不可用', icon: 'none' })
      });
    },
    onQRCode() {
      // 使用后端自研二维码（与标签预览同源，内容为 sys_config.msds.label.qr.base + 化学品ID），
      // 不再把化学品 ID/CAS 发往第三方二维码服务；接口异常时弹窗显示兜底文案。
      const base = (config.baseUrl || '').replace(/\/$/, '');
      this.qrCodeUrl = base ? base + '/system/msds/label/public/qr/' + this.chemical.id + '.png' : '';
      this.$refs.qrPopup.open();
    },
    onQrCodeError() {
      this.qrCodeUrl = '';
    },
    closeQRCode() {
      this.$refs.qrPopup.close();
    },
    handleCallSupplier() {
      if (this.supplierInfo && this.supplierInfo.phone) {
        uni.makePhoneCall({
          phoneNumber: this.supplierInfo.phone
        });
      }
    },
    handleRelatedClick(item) {
      uni.redirectTo({
        url: `/pages/detail/index?id=${item.msdsId || item.id}`
      });
    },
    async fetchRelatedProducts(currentId) {
      try {
        const res = await publicListMsds({ pageNum: 1, pageSize: 6 });
        if (res.rows) {
          this.relatedProducts = res.rows
            .filter(item => (item.msdsId != currentId && item.id != currentId))
            .slice(0, 5);
        }
      } catch (e) {
        console.error('Fetch related products failed', e);
      }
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
  font-family: $sans;
  color: $ink;
}

/* ---------------- 导航栏 ---------------- */
.nav-bar {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  z-index: 100;
  background-color: rgba(242, 239, 231, 0.96);
  border-bottom: 1px solid $rule;
}
.nav-inner {
  height: 88rpx;
  padding: 0 30rpx;
  display: flex;
  align-items: center;
}
.nav-back {
  width: 60rpx;
  height: 60rpx;
  margin-right: 18rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid $rule-2;
  border-radius: $radius;
}
.nav-titles {
  display: flex;
  flex-direction: column;
}
.nav-title {
  font-family: $serif;
  font-size: 30rpx;
  font-weight: 600;
  letter-spacing: 6rpx;
  color: $ink;
  line-height: 1.2;
}
.nav-en {
  font-family: $mono;
  font-size: 17rpx;
  letter-spacing: 2rpx;
  color: $ink-3;
  margin-top: 6rpx;
}

.content {
  position: relative;
  z-index: 1;
  padding: 24rpx 30rpx 0;
}

.loading-container {
  padding-top: 60rpx;
  text-align: center;
  color: $ink-3;
}

/* ---------------- 档案封面 ---------------- */
.cover {
  background-color: $paper-2;
  border: 1px solid $rule;
  border-radius: $radius;
  overflow: hidden;
}
.cover-hd {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding: 14rpx 24rpx;
  background-color: $red;
}
.cover-hd-cn {
  font-family: $serif;
  font-size: 24rpx;
  font-weight: 600;
  letter-spacing: 6rpx;
  color: #FFFDF8;
}
.cover-hd-en {
  font-family: $mono;
  font-size: 18rpx;
  letter-spacing: 3rpx;
  color: rgba(255, 253, 248, 0.82);
}
.cover-bd {
  padding: 26rpx 24rpx 24rpx;
}
.cover-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
  margin-bottom: 18rpx;
}
.cover-name {
  display: block;
  font-family: $serif;
  font-size: 50rpx;
  font-weight: 600;
  letter-spacing: 4rpx;
  line-height: 1.28;
  color: $ink;
}
.cover-en {
  display: block;
  margin-top: 10rpx;
  font-family: $mono;
  font-size: 21rpx;
  letter-spacing: 2rpx;
  color: $ink-3;
}
.cover-meta {
  display: flex;
  flex-wrap: wrap;
  margin-top: 22rpx;
  padding-top: 18rpx;
  border-top: 1px solid $rule;
}
.cm {
  display: flex;
  align-items: center;
  margin-right: 40rpx;
}
.cm-k {
  font-family: $mono;
  font-size: 20rpx;
  letter-spacing: 2rpx;
  color: $ink-3;
  margin-right: 10rpx;
}
.cm-v {
  font-family: $mono;
  font-size: 23rpx;
  color: $ink;
}

/* 危险性提示条 */
.cover-strip {
  display: flex;
  align-items: flex-start;
  padding: 16rpx 24rpx;
  background-color: $red-10;
  border-top: 1px solid rgba(178, 58, 50, 0.28);
}
.strip-tag {
  flex: 0 0 auto;
  margin-right: 14rpx;
  padding: 2rpx 10rpx;
  font-family: $mono;
  font-size: 19rpx;
  letter-spacing: 2rpx;
  color: $red;
  border: 1px solid rgba(178, 58, 50, 0.45);
  border-radius: $radius;
}
.strip-txt {
  flex: 1;
  font-size: 24rpx;
  line-height: 1.6;
  color: $ink-2;
}

/* ---------------- 快捷操作 ---------------- */
.acts {
  display: flex;
  margin-top: 20rpx;
  background-color: $paper-2;
  border: 1px solid $rule;
  border-radius: $radius;
  overflow: hidden;
}
.act {
  position: relative;
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20rpx 0;
}
.act + .act {
  border-left: 1px solid $rule;
}
.act:active {
  background-color: $paper-3;
}
.act-t {
  margin-top: 8rpx;
  font-family: $mono;
  font-size: 20rpx;
  letter-spacing: 2rpx;
  color: $ink-2;
}
.act.on .act-t {
  color: $red;
}
.share-btn-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  opacity: 0;
  z-index: 2;
}

/* ---------------- 档案卡片 ---------------- */
.arc {
  margin-top: 26rpx;
  background-color: $paper-2;
  border: 1px solid $rule;
  border-radius: $radius;
  overflow: hidden;
}
.arc-hd {
  display: flex;
  align-items: baseline;
  padding: 20rpx 24rpx 16rpx;
  border-bottom: 1px solid $rule;
}
.arc-n {
  margin-right: 14rpx;
  font-family: $mono;
  font-size: 19rpx;
  letter-spacing: 2rpx;
  color: $blue;
}
.arc-t {
  font-family: $serif;
  font-size: 31rpx;
  font-weight: 600;
  letter-spacing: 4rpx;
  color: $ink;
}
.arc-l {
  margin-left: auto;
  font-family: $mono;
  font-size: 18rpx;
  letter-spacing: 3rpx;
  color: $ink-3;
}
.arc-bd {
  padding: 4rpx 24rpx 22rpx;
}
.arc-bd-tight {
  padding: 0 24rpx;
}

/* 档案字段行 */
.row {
  display: flex;
  align-items: baseline;
  padding: 17rpx 0;
  border-bottom: 1px solid $rule;
}
.row:last-child {
  border-bottom: none;
}
.row-k {
  width: 180rpx;
  flex: 0 0 auto;
  font-family: $mono;
  font-size: 21rpx;
  letter-spacing: 1rpx;
  color: $ink-3;
}
.row-v {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
}
.row-vt {
  font-family: $serif;
  font-size: 27rpx;
  line-height: 1.6;
  color: $ink;
  word-break: break-all;
  text-align: right;
}
/* 长值改为左对齐，避免右对齐换行后参差 */
.row-v-long {
  text-align: left;
}

/* 键值说明块 */
.kv {
  padding: 18rpx 0;
  border-bottom: 1px solid $rule;
}
.kv:last-child {
  border-bottom: none;
}
.kv-k {
  display: block;
  font-family: $mono;
  font-size: 20rpx;
  letter-spacing: 2rpx;
  color: $blue;
  margin-bottom: 8rpx;
}
.kv-v {
  display: block;
  font-size: 26rpx;
  line-height: 1.8;
  color: $ink-2;
}

/* ---------------- GHS 象形图 ---------------- */
.hz-class {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16rpx 24rpx;
  padding: 22rpx 0;
  border-bottom: 1px solid $rule;
}
.ghs-row {
  display: flex;
  flex-wrap: wrap;
  gap: 24rpx;
}
.ghs {
  width: 116rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.ghs-dia {
  width: 72rpx;
  height: 72rpx;
  border: 3rpx solid $red;
  background-color: #FFFDF8;
  transform: rotate(45deg);
  display: flex;
  align-items: center;
  justify-content: center;
}
.ghs-in {
  transform: rotate(-45deg);
}
.ghs-l {
  margin-top: 16rpx;
  font-family: $serif;
  font-size: 23rpx;
  color: $ink;
}
.ghs-c {
  margin-top: 4rpx;
  font-family: $mono;
  font-size: 17rpx;
  letter-spacing: 1rpx;
  color: $ink-3;
}

/* ---------------- 危险性区块 ---------------- */
.emg {
  margin: 20rpx 0;
  padding: 18rpx 20rpx;
  background-color: $red-10;
  border-left: 4rpx solid $red;
}
.emg-hd {
  display: flex;
  align-items: center;
  margin-bottom: 8rpx;
}
.emg-t {
  margin-left: 8rpx;
  font-family: $mono;
  font-size: 20rpx;
  letter-spacing: 2rpx;
  color: $red;
}
.emg-v {
  display: block;
  font-size: 25rpx;
  line-height: 1.8;
  color: $ink-2;
}
.hz-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12rpx;
  margin-left: auto;
}
.wbadge {
  padding: 4rpx 12rpx;
  font-family: $mono;
  font-size: 21rpx;
  letter-spacing: 2rpx;
  color: $red;
  background-color: $red-10;
  border: 1px solid rgba(178, 58, 50, 0.45);
  border-radius: $radius;
}

/* ---------------- 健康危害 ---------------- */
.hz-item {
  display: flex;
  align-items: flex-start;
  padding: 18rpx 0;
  border-bottom: 1px solid $rule;
}
.hz-item:last-child {
  border-bottom: none;
}
.hz-txt {
  flex: 1;
  margin-left: 14rpx;
  font-size: 26rpx;
  line-height: 1.7;
  color: $ink-2;
}
.hz-type {
  font-weight: 600;
  color: $ink;
}

/* ---------------- 急救措施 ---------------- */
.aid-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14rpx;
  padding: 22rpx 0 4rpx;
}
.aid {
  padding: 18rpx 18rpx 20rpx;
  background-color: $paper-2;
  border: 1px solid rgba(178, 58, 50, 0.30);
  border-radius: $radius;
}
.aid-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10rpx;
}
.aid-t {
  font-family: $serif;
  font-size: 26rpx;
  font-weight: 600;
  letter-spacing: 2rpx;
  color: $ink;
}
.aid-d {
  display: block;
  font-size: 23rpx;
  line-height: 1.65;
  color: $ink-2;
}

/* 对医生的提示 */
.advice {
  margin-top: 18rpx;
  padding: 18rpx 20rpx;
  background-color: $blue-08;
  border-left: 4rpx solid $blue;
}
.advice-hd {
  display: flex;
  align-items: center;
  margin-bottom: 12rpx;
}
.advice-t {
  margin-left: 8rpx;
  font-family: $serif;
  font-size: 26rpx;
  font-weight: 600;
  letter-spacing: 2rpx;
  color: $blue;
}
.advice-l {
  margin-left: auto;
  font-family: $mono;
  font-size: 17rpx;
  letter-spacing: 2rpx;
  color: $ink-3;
}
.advice-li {
  display: flex;
  align-items: flex-start;
  padding: 8rpx 0;
}
.advice-dot {
  width: 8rpx;
  height: 8rpx;
  margin: 12rpx 12rpx 0 0;
  flex: 0 0 auto;
  border-radius: 50%;
  background-color: $blue;
}
.advice-txt {
  flex: 1;
  font-size: 24rpx;
  line-height: 1.7;
  color: $ink-2;
}

/* ---------------- 防护措施 ---------------- */
.kv-sec + .kv-sec {
  margin-top: 22rpx;
  padding-top: 22rpx;
  border-top: 1px solid $rule;
}
.kv-hd {
  display: flex;
  align-items: center;
  margin-bottom: 12rpx;
}
.kv-hd-t {
  margin-left: 8rpx;
  font-family: $serif;
  font-size: 26rpx;
  font-weight: 600;
  letter-spacing: 2rpx;
  color: $ink;
}
.kv-li {
  display: flex;
  align-items: flex-start;
  padding: 7rpx 0;
}
.kv-dot {
  width: 8rpx;
  height: 8rpx;
  margin: 12rpx 12rpx 0 0;
  flex: 0 0 auto;
  border-radius: 50%;
  background-color: $blue;
}
.kv-txt {
  flex: 1;
  font-size: 25rpx;
  line-height: 1.7;
  color: $ink-2;
}

/* ---------------- 供应商 ---------------- */
.sup-main {
  display: flex;
  align-items: center;
  padding: 24rpx 0 20rpx;
}
.sup-logo {
  width: 76rpx;
  height: 76rpx;
  margin-right: 18rpx;
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: $blue-08;
  border: 1px solid rgba(27, 79, 140, 0.22);
  border-radius: $radius;
}
.sup-logo text {
  font-family: $serif;
  font-size: 30rpx;
  font-weight: 600;
  color: $blue;
}
.sup-txt {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.sup-name {
  font-family: $serif;
  font-size: 29rpx;
  font-weight: 600;
  letter-spacing: 2rpx;
  color: $ink;
}
.sup-phone {
  margin-top: 8rpx;
  font-family: $mono;
  font-size: 21rpx;
  letter-spacing: 1rpx;
  color: $blue;
}
.sup-call {
  flex: 0 0 auto;
  margin-left: 16rpx;
  padding: 10rpx 22rpx;
  background-color: $blue;
  border-radius: $radius;
}
.sup-call text {
  font-family: $sans;
  font-size: 24rpx;
  letter-spacing: 2rpx;
  color: #FFFDF8;
}
.sup-call:active {
  opacity: 0.86;
}
.sup-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12rpx;
  padding-bottom: 4rpx;
}
.sup-cell {
  padding: 14rpx 16rpx;
  background-color: $paper-3;
  border-radius: $radius;
}
.sup-cell.wide {
  grid-column: 1 / -1;
}
.sup-k {
  display: block;
  font-family: $mono;
  font-size: 19rpx;
  letter-spacing: 2rpx;
  color: $ink-3;
}
.sup-v {
  display: block;
  margin-top: 6rpx;
  font-size: 24rpx;
  line-height: 1.5;
  color: $ink;
}

/* ---------------- 下载 ---------------- */
.dl {
  margin-top: 30rpx;
  height: 92rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: $ink;
  border-radius: $radius;
}
.dl text {
  margin-left: 12rpx;
  font-family: $serif;
  font-size: 30rpx;
  letter-spacing: 6rpx;
  color: #F7F4EC;
}
.dl:active {
  opacity: 0.88;
}

/* ---------------- 最新收录 ---------------- */
.rel {
  display: flex;
  align-items: center;
  padding: 20rpx 0;
  border-bottom: 1px solid $rule;
}
.rel:last-child {
  border-bottom: none;
}
.rel-ic {
  width: 60rpx;
  height: 60rpx;
  margin-right: 16rpx;
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: $paper-3;
  border: 1px solid $rule;
  border-radius: $radius;
}
.rel-ic text {
  font-family: $serif;
  font-size: 26rpx;
  color: $ink-2;
}
.rel-txt {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.rel-name {
  font-family: $serif;
  font-size: 27rpx;
  letter-spacing: 1rpx;
  color: $ink;
}
.rel-cas {
  margin-top: 6rpx;
  font-family: $mono;
  font-size: 20rpx;
  letter-spacing: 1rpx;
  color: $ink-3;
}

/* ---------------- 二维码弹层 ---------------- */
.qr {
  width: 560rpx;
  padding: 32rpx 28rpx 28rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  background-color: $paper-2;
  border: 1px solid $rule;
  border-radius: $radius;
}
.qr-t {
  font-family: $serif;
  font-size: 32rpx;
  font-weight: 600;
  letter-spacing: 4rpx;
  color: $ink;
}
.qr-img {
  width: 360rpx;
  height: 360rpx;
  margin: 22rpx 0 18rpx;
}
.qr-fallback {
  width: 360rpx;
  min-height: 120rpx;
  margin: 22rpx 0 18rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  text-align: center;
  font-size: 24rpx;
  line-height: 1.6;
  color: $ink-3;
}
.qr-name {
  font-family: $serif;
  font-size: 28rpx;
  color: $ink;
}
.qr-cas {
  margin-top: 8rpx;
  font-family: $mono;
  font-size: 21rpx;
  letter-spacing: 1rpx;
  color: $ink-3;
}
.qr-btn {
  width: 100%;
  margin-top: 24rpx;
  padding: 18rpx 0;
  text-align: center;
  border: 1px solid $ink;
  border-radius: $radius;
}
.qr-btn text {
  font-family: $sans;
  font-size: 27rpx;
  letter-spacing: 4rpx;
  color: $ink;
}
.qr-btn:active {
  background-color: $paper-3;
}

.safe-area-bottom {
  height: calc(60rpx + env(safe-area-inset-bottom));
}
</style>
