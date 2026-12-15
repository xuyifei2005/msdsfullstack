import type { ThemeConfig } from 'antd';

/**
 * antd v5 主题令牌覆盖 —— 文字可读性（WCAG AA）专用
 *
 * 背景：本项目历史上多次出现「模块内容看得见但看不清」。根因有两类：
 *   1) 深色主题残留样式压到明亮风格页面上（白底白字 / 深底深字）；
 *   2) antd 默认的浅色文字令牌在白底上本来就低于 AA 对比度
 *      （colorTextDescription = rgba(0,0,0,.45) 只有 3.35:1，
 *        colorTextPlaceholder = rgba(0,0,0,.25) 只有 1.83:1）。
 * 这里在唯一的入口处把默认令牌压深，保证全局文字对比度达标；
 * 页面私有样式仍需各自保证，改完样式请跑 `npm run contrast:audit` 复核。
 *
 * 对比度口径：正文 >= 4.5:1，大字（>=18px 或 >=14px 粗体）>= 3:1（WCAG 2.1 AA）。
 */
export const antdTheme: ThemeConfig = {
  token: {
    // 主色：antd 默认 #0958d9 压白字只有 4.0:1，#096dd9 为 5.0:1
    colorPrimary: '#096dd9',
    colorInfo: '#096dd9',
    colorInfoText: '#0958d9',
    colorLink: '#096dd9',
    colorLinkHover: '#0958d9',
    colorLinkActive: '#0958d9',

    // 状态色：默认的 #237804 / #cf1322 / #ad4e00 配白字均不达标
    colorSuccess: '#237804',
    colorSuccessText: '#237804',
    colorSuccessBg: '#f6ffed',
    colorWarning: '#ad4e00',
    colorWarningText: '#ad4e00',
    colorWarningBg: '#fffbe6',
    colorError: '#cf1322',
    colorErrorText: '#cf1322',
    colorErrorBg: '#fff2f0',

    // 文字层级：antd 默认 rgba(0,0,0,.45)/rgba(0,0,0,.25) 在白底上仅 3.35:1 / 1.83:1
    colorText: '#0f172a',
    colorTextSecondary: '#475569',
    colorTextTertiary: '#526176',
    colorTextQuaternary: '#526176',
    colorTextDescription: 'rgba(0, 0, 0, 0.65)',
    colorTextPlaceholder: 'rgba(0, 0, 0, 0.55)',
    colorTextDisabled: 'rgba(0, 0, 0, 0.45)',
    colorTextLightSolid: '#ffffff',
  },
};

export default antdTheme;
