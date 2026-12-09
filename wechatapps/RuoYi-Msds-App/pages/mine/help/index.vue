<template>
  <view class="help-container">
    <!-- Custom Navbar -->
    <u-navbar
      title="常见问题"
      :autoBack="true"
      placeholder
      bgColor="transparent"
      leftIconColor="#1C1B18"
      titleStyle="color: #1C1B18; font-weight: 600;"
    ></u-navbar>

    <view class="content-wrapper">
      <view v-for="(item, findex) in list" :key="findex" class="section-group">
        <view class="section-title">
          <i :class="item.icon" style="margin-right: 10rpx;"></i> {{ item.title }}
        </view>

        <view class="glass-card">
          <u-cell-group :border="false">
            <u-cell
              v-for="(child, zindex) in item.childList"
              :key="zindex"
              :title="child.title"
              :isLink="true"
              @click="handleText(child)"
            ></u-cell>
          </u-cell-group>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
  import { listFaq } from "@/api/system/faq";

  // 本地兜底问答：后端 FAQ 接口未对游客开放（或后台未维护数据）时，页面仍有完整内容，避免空页被判功能不完整
  const FALLBACK_FAQ = [
    {
      title: '如何按 CAS 号或名称检索化学品？',
      answer: '在首页搜索框或「检索文档」页输入中文名、别名、英文名、CAS 号（例如硫酸 7664-93-9）或分子式，系统按匹配精度排序展示结果；也可以通过「易制毒 / 易制爆 / 剧毒 / 一般」分类标签快速筛选。'
    },
    {
      title: '标签预览怎么使用？',
      answer: '进入化学品详情页，点击「标签预览」，即可查看按 GB 15258 版式排列的 GHS 标签要素（象形图、警示词、危险性说明、供应商信息与二维码）。手机端仅供核对，正式打印请在电脑端打印工作台完成，小程序内不提供打印服务。'
    },
    {
      title: '扫码查阅支持哪些二维码？',
      answer: '支持本系统生成的化学品二维码（内含化学品 ID 与 CAS 号），也兼容直接包含 CAS 号的文本二维码；扫码后可直接打开对应化学品详情页。'
    },
    {
      title: '收藏和浏览历史保存在哪里？',
      answer: '收藏与浏览历史仅保存在当前手机的小程序本地存储中，无需联网即可查看；卸载小程序、清理微信缓存或更换设备后会丢失，请留意备份。'
    },
    {
      title: '为什么有些化学品带有「易制毒 / 易制爆 / 剧毒」标签？',
      answer: '这是依据国家公开的监管名录做的分类标注，用于实验室台账与领用审批时快速识别管控级别。本小程序不提供任何化学品购买、询价、供应商联系方式或交易跳转，功能等同于一本可检索的化学品安全手册。'
    },
    {
      title: 'SDS 数据来源于哪里？',
      answer: '数据来源于各供应商随货提供的安全技术说明书，以及公开的化学品安全数据集整理，仅做结构化存储与检索展示，仅供参考；实际使用请以供应商提供的原件为准，本系统不作为合规判定依据。'
    },
    {
      title: '发现资料错误或缺失如何反馈？',
      answer: '可在「我的 → 意见反馈」中提交问题与建议（需登录），也可以通过《隐私政策》中公示的联系方式与运营方联系，我们会在核实后更新。'
    },
    {
      title: '小程序是否收费？',
      answer: '首版全部检索、详情查阅与标签预览均免费开放，不提供付费会员、虚拟支付或任何交易功能。'
    }
  ]

  export default {
    data() {
      return {
        list: []
      }
    },
    onLoad() {
      this.getList();
    },
    methods: {
      // 统一构造页面结构（后端数据或本地兜底共用）
      buildList(rows) {
        const childList = (rows || []).map(item => ({
          id: item.faqId,
          title: item.question,
          answer: item.answer,
          createTime: item.createTime
        })).filter(item => item.title)
        this.list = [{
          icon: 'iconfont icon-help',
          title: '常见问题',
          childList: childList.length ? childList : FALLBACK_FAQ
        }];
      },
      getList() {
        listFaq().then(response => {
          const rows = (response && response.rows) || [];
          this.buildList(rows);
        }).catch(() => {
          // 游客 401 / 网络异常时使用本地问答，保证页面非空
          this.buildList([]);
        });
      },
      handleText(item) {
        uni.setStorageSync('currentFaq', item);
        this.$tab.navigateTo(`/pages/mine/help/detail`)
      }
    }
  }
</script>

<style lang="scss" scoped>
@import "@/static/scss/bridge.scss";
  page {
    background-color: #F2EFE7;
  }

  .help-container {
    position: relative;
    min-height: 100vh;
    background-color: #F2EFE7;
  }

  .content-wrapper {
    position: relative;
    z-index: 1;
    padding: 30rpx;
  }

  .section-group {
    margin-bottom: 40rpx;
  }

  .section-title {
    font-size: 30rpx;
    font-weight: 600;
    color: #1C1B18;
    margin-bottom: 20rpx;
    padding-left: 10rpx;
    display: flex;
    align-items: center;
  }

  .glass-card {
    background: #FFFDF8;
    border-radius: 16rpx;
    border: 1rpx solid #D8D1BF;
    overflow: hidden;
  }
</style>
