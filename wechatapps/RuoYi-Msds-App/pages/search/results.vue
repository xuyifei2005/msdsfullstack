<template>
  <view class="page-container">
    <!-- 背景图片/效果 -->
    <view class="glass-bg"></view>

    <!-- 自定义导航栏 -->
    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-content">
        <view class="back-btn" @click="onBack">
          <uni-icons type="arrow-left" color="#007AFF" size="20"></uni-icons>
          <text class="back-text">返回</text>
        </view>
        <view class="search-box">
          <uni-icons type="search" color="#909399" size="16"></uni-icons>
          <input 
            v-model="keyword" 
            type="text" 
            class="search-input" 
            placeholder="搜索化学品..." 
            confirm-type="search"
            @confirm="onSearch"
          />
          <uni-icons v-if="keyword" type="clear" color="#909399" size="16" @click="clearKeyword"></uni-icons>
        </view>
      </view>
    </view>

    <!-- 占位符，防止内容被导航栏遮挡 -->
    <view :style="{ height: (44 + statusBarHeight) + 'px' }"></view>

    <!-- 主内容区域 -->
    <view class="content">
      <!-- 监管分类标签：默认全部，数量来自真实名录匹配，手机端也可横向滑动切换 -->
      <view class="category-section">
        <view class="category-head">
          <text class="section-title">监管分类</text>
          <text class="category-tip">按法规名录 CAS 匹配</text>
        </view>
        <scroll-view class="category-scroll" scroll-x enable-flex>
          <view class="category-list">
            <view
              class="category-card"
              v-for="cat in categories"
              :key="cat.categoryCode"
              :class="{ active: currentCategory === cat.categoryCode }"
              :style="currentCategory === cat.categoryCode ? { borderColor: cat.color } : {}"
              @click="onCategoryChange(cat.categoryCode)"
            >
              <view class="card-dot" :style="{ backgroundColor: cat.color || '#1677ff' }"></view>
              <text class="card-name" :style="currentCategory === cat.categoryCode ? { color: cat.color } : {}">{{ cat.shortName }}</text>
              <text class="card-count">{{ cat.count || 0 }}</text>
            </view>
          </view>
        </scroll-view>
        <scroll-view v-if="subCategories.length > 0" class="sub-scroll" scroll-x enable-flex>
          <view class="sub-list">
            <view
              class="sub-chip"
              :class="{ active: !currentSubCategory }"
              @click="onSubChange('')"
            >全部</view>
            <view
              class="sub-chip"
              v-for="sub in subCategories"
              :key="sub"
              :class="{ active: currentSubCategory === sub }"
              @click="onSubChange(sub)"
            >{{ sub }}</view>
          </view>
        </scroll-view>
      </view>

      <view class="result-count">
        <text class="count-text">找到 <text class="count-number">{{ resultTotal }}</text> 条结果</text>
      </view>

      <view 
        class="result-item" 
        v-for="(item, index) in resultList" 
        :key="index"
        @click="onItemClick(item)"
      >
        <view class="result-title">{{ item.name }}</view>
        <view class="result-subtitle">CAS号: {{ item.cas }}</view>
        
        <view class="tags-container">
          <view
            class="result-tag category-tag"
            v-for="(name, tagIndex) in item.categoryNames"
            :key="'c' + tagIndex"
          >
            {{ name }}
          </view>
          <view 
            class="result-tag" 
            v-for="(tag, tagIndex) in item.tags" 
            :key="tagIndex"
          >
            {{ tag }}
          </view>
        </view>
        
        <view class="danger-level">
          <view class="danger-dot" :class="item.dangerLevel"></view>
          <text class="danger-text">{{ getDangerText(item.dangerLevel) }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import { listMsds, listRegulatoryCategories } from "@/api/msds/msds";

export default {
  data() {
    return {
      statusBarHeight: 20, // 默认值，会在onLoad中更新
      keyword: '',
      resultList: [],
      resultTotal: 0,
      categories: [],
      currentCategory: 'ALL',
      currentSubCategory: ''
    };
  },
  computed: {
    subCategories() {
      const current = this.categories.find(c => c.categoryCode === this.currentCategory);
      return current && current.subCategories
        ? current.subCategories.split(',').map(s => s.trim()).filter(Boolean)
        : [];
    }
  },
  onLoad(options) {
    // 获取系统状态栏高度
    const systemInfo = uni.getSystemInfoSync();
    this.statusBarHeight = systemInfo.statusBarHeight || 20;

    if (options.keyword) {
      this.keyword = decodeURIComponent(options.keyword);
      this.doSearch();
    } else {
      this.loadCategories();
    }
  },
  methods: {
    onBack() {
      uni.navigateBack();
    },
    onSearch() {
      this.doSearch();
    },
    /** 切换监管分类，按真实名录条件重新检索 */
    onCategoryChange(code) {
      if (this.currentCategory === code) return;
      this.currentCategory = code;
      this.currentSubCategory = '';
      this.doSearch();
    },
    onSubChange(sub) {
      if (this.currentSubCategory === sub) return;
      this.currentSubCategory = sub;
      this.doSearch();
    },
    loadCategories() {
      listRegulatoryCategories({ productName: this.keyword }).then(res => {
        this.categories = (res && res.data) || [];
      }).catch(() => {
        this.categories = [];
      });
    },
    doSearch() {
      if (!this.keyword) return;

      const query = {
        productName: this.keyword,
        pageSize: 100,
        regulatoryCategory: this.currentCategory,
        regulatorySubCategory: this.currentSubCategory || undefined
      };

      uni.showLoading({ title: '搜索中...' });
      // 列表与分类数量均来自同一后端真实数据，分类数量随关键词变化
      Promise.all([
        listMsds(query),
        listRegulatoryCategories({ productName: this.keyword }).catch(() => null)
      ]).then(([response, categoryRes]) => {
        uni.hideLoading();
        this.resultTotal = response.total || 0;
        this.resultList = (response.rows || []).map(item => ({
          id: item.id,
          name: `${item.productName} ${item.productEnglishName ? '(' + item.productEnglishName + ')' : ''}`,
          cas: item.casNumber,
          categoryNames: (item.categoryNames || '').split(',').map(s => s.trim()).filter(Boolean),
          tags: item.dangerousGoodsNumber ? ['危险货物'] : [],
          dangerLevel: item.dangerousGoodsNumber ? 'high' : 'low' // 简单逻辑
        }));
        if (categoryRes && categoryRes.data) {
          this.categories = categoryRes.data;
        }
      }).catch(() => {
        uni.hideLoading();
      });
    },
    clearKeyword() {
      this.keyword = '';
      this.resultList = [];
      this.resultTotal = 0;
      this.loadCategories();
    },
    onItemClick(item) {
      // 跳转到详情页
      uni.navigateTo({
        url: `/pages/detail/index?id=${item.id}`
      });
    },
    getDangerText(level) {
      const map = {
        high: '高危险性',
        medium: '中等危险性',
        low: '低危险性'
      };
      return map[level] || '未知';
    }
  }
};
</script>

<style lang="scss" scoped>
@import "@/static/scss/bridge.scss";
.page-container {
  min-height: 100vh;
  background-color: #f5f5f7;
  position: relative;
}

.glass-bg {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-image: url('https://images.unsplash.com/photo-1579546929518-9e396f3cc809?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxleHBsb3JlLWZlZWR8MXx8fGVufDB8fHx8&w=1000&q=80');
  background-size: cover;
  background-position: center;
  opacity: 0.2;
  z-index: 0;
  filter: saturate(1.2) brightness(1.1);
  animation: subtle-move 30s infinite alternate ease-in-out;
}

@keyframes subtle-move {
  0% {
    background-position: 0% 0%;
    transform: scale(1.02);
  }
  50% {
    transform: scale(1.0);
  }
  100% {
    background-position: 100% 100%;
    transform: scale(1.02);
  }
}

.nav-bar {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  background-color: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  z-index: 100;
  border-bottom: 1px solid rgba(0, 0, 0, 0.1);
  
  .nav-content {
    height: 44px;
    display: flex;
    align-items: center;
    padding: 0 16px;
  }
}

.back-btn {
  display: flex;
  align-items: center;
  margin-right: 10px;
  
  .back-text {
    font-size: 16px;
    color: #007AFF;
    margin-left: 4px;
  }
}

.search-box {
  flex: 1;
  background-color: rgba(142, 142, 147, 0.12);
  border-radius: 10px;
  padding: 6px 12px;
  height: 36px;
  display: flex;
  align-items: center;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  
  &:active {
     background-color: rgba(142, 142, 147, 0.18);
  }

  .search-input {
    flex: 1;
    background: transparent;
    border: none;
    margin-left: 8px;
    margin-right: 8px;
    font-size: 16px;
    height: 100%;
  }
}

.content {
  position: relative;
  z-index: 1;
  padding: 16px;
  padding-bottom: 40px;
}

.category-section {
  background-color: rgba(255, 255, 255, 0.88);
  border-radius: 14px;
  padding: 14px 12px 10px;
  margin-bottom: 16px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.04);

  .category-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 10px;

    .section-title {
      font-size: 15px;
      font-weight: 700;
      color: #1d1d1f;
    }

    .category-tip {
      font-size: 11px;
      color: #909399;
    }
  }

  .category-scroll {
    width: 100%;
    white-space: nowrap;
  }

  .category-list {
    display: flex;
    flex-direction: row;
    align-items: stretch;
  }

  .category-card {
    display: flex;
    flex-direction: row;
    align-items: center;
    flex-shrink: 0;
    min-width: 104px;
    margin-right: 8px;
    padding: 10px 10px;
    border: 1px solid #e5e7eb;
    border-radius: 10px;
    background-color: #fff;
    transition: all 0.18s ease;

    &.active {
      border-width: 1px;
      background-color: #f8fafc;
      font-weight: 700;
    }

    .card-dot {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      margin-right: 6px;
      flex-shrink: 0;
    }

    .card-name {
      font-size: 13px;
      color: #64748b;
      flex: 1;
    }

    .card-count {
      font-size: 12px;
      font-weight: 600;
      color: #94a3b8;
      margin-left: 6px;
    }
  }

  .sub-scroll {
    width: 100%;
    white-space: nowrap;
    margin-top: 10px;
  }

  .sub-list {
    display: flex;
    flex-direction: row;
  }

  .sub-chip {
    flex-shrink: 0;
    padding: 4px 12px;
    margin-right: 8px;
    border: 1px solid #e5e7eb;
    border-radius: 999px;
    background-color: #f8fafc;
    color: #64748b;
    font-size: 12px;

    &.active {
      border-color: #1677ff;
      color: #1677ff;
      background-color: #e6f4ff;
      font-weight: 600;
    }
  }
}

.result-count {
  margin-bottom: 16px;
  
  .count-text {
    font-size: 14px;
    color: #606266;
    
    .count-number {
      font-weight: 600;
      color: #1d1d1f;
      margin: 0 4px;
    }
  }
}

.result-item {
  background-color: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(5px);
  -webkit-backdrop-filter: blur(5px);
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  position: relative;
  overflow: hidden;
  
  &:active {
    transform: scale(0.98);
    background-color: rgba(240, 240, 245, 0.9);
    box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  }
  
  .result-title {
    font-size: 18px;
    font-weight: 600;
    color: #1d1d1f;
    margin-bottom: 4px;
  }
  
  .result-subtitle {
    font-size: 14px;
    color: #6e6e73;
    margin-bottom: 8px;
  }
  
  .tags-container {
    display: flex;
    flex-wrap: wrap;
    margin-bottom: 8px;
    
    .result-tag {
      background-color: rgba(0, 122, 255, 0.1);
      color: #007AFF;
      padding: 4px 8px;
      border-radius: 4px;
      font-size: 12px;
      font-weight: 500;
      margin-right: 8px;
      margin-bottom: 4px;
    }
  }
  
  .danger-level {
    display: flex;
    align-items: center;
    margin-top: 8px;
    
    .danger-dot {
      width: 10px;
      height: 10px;
      border-radius: 50%;
      margin-right: 6px;
      
      &.high { background-color: #FF3B30; }
      &.medium { background-color: #FF9500; }
      &.low { background-color: #34C759; }
    }
    
    .danger-text {
      font-size: 12px;
      color: #86868b;
    }
  }
}
</style>
