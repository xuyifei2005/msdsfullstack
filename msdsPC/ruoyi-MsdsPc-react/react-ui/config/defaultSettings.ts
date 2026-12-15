import { ProLayoutProps } from '@ant-design/pro-components';

/**
 * @name
 */
const Settings: ProLayoutProps & {
  pwa?: boolean;
  logo?: string;
} = {
  navTheme: 'light',
  // 现代明亮风格
  // 布局层主色同样压深，保证菜单选中态文字在浅蓝底上可读（>= 4.5:1）
  colorPrimary: '#096dd9',
  colorSuccess: '#237804',
  colorWarning: '#ad4e00',
  colorError: '#cf1322',
  colorInfo: '#096dd9',
  layout: 'mix',
  contentWidth: 'Fluid',
  fixedHeader: false,
  fixSiderbar: true,
  colorWeak: false,
  title: '安全智库',
  pwa: true,
  logo: '/msds-logo.svg',
  iconfontUrl: '',
  collapsed: false, // 强制侧边栏默认展开
  token: {
    // 参见ts声明，demo 见文档，通过token 修改样式
    //https://procomponents.ant.design/components/layout#%E9%80%9A%E8%BF%87-token-%E4%BF%AE%E6%94%B9%E6%A0%B7%E5%BC%8F
    colorBgAppList: '#f8fafc',
    colorBgLayout: '#f1f5f9',
    colorBgSpotlight: '#ffffff',
    colorBgContainer: '#ffffff',
    colorBorder: '#e2e8f0',
    colorBorderSecondary: '#f1f5f9',
    colorTextBase: '#1e293b',
    colorTextSecondary: '#64748b',
    colorTextTertiary: '#94a3b8',
    colorTextQuaternary: '#cbd5e1',
    colorFillAlter: 'rgba(24, 144, 255, 0.06)',
    colorFillContent: 'rgba(24, 144, 255, 0.04)',
    colorFillSecondary: 'rgba(24, 144, 255, 0.02)',
    colorBgTextHover: 'rgba(24, 144, 255, 0.06)',
    colorBgSpotlightHover: 'rgba(67, 205, 128, 0.08)',
    borderRadius: 12,
    fontDefault: `Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif`,
  },
};

export default Settings;
