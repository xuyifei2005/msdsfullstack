/**
 * @name umi 的路由配置
 * @description 只支持 path,component,routes,redirect,wrappers,name,icon 的配置
 * @param path  path 只支持两种占位符配置，第一种是动态参数 :id 的形式，第二种是 * 通配符，通配符只能出现路由字符串的最后。
 * @param component 配置 location 和 path 匹配后用于渲染的 React 组件路径。可以是绝对路径，也可以是相对路径，如果是相对路径，会从 src/pages 开始找起。
 * @param routes 配置子路由，通常在需要为多个路径增加 layout 组件时使用。
 * @param redirect 配置路由跳转
 * @param wrappers 配置路由组件的包装组件，通过包装组件可以为当前的路由组件组合进更多的功能。 比如，可以用于路由级别的权限校验
 * @param name 配置路由的标题，默认读取国际化文件 menu.ts 中 menu.xxxx 的值，如配置 name 为 login，则读取 menu.ts 中 menu.login 的取值作为标题
 * @param icon 配置路由的图标，取值参考 https://ant.design/components/icon-cn， 注意去除风格后缀和大小写，如想要配置图标为 <StepBackwardOutlined /> 则取值应为 stepBackward 或 StepBackward，如想要配置图标为 <UserOutlined /> 则取值应为 user 或者 User
 * @doc https://umijs.org/docs/guides/routes
 */
export default [
  {
    path: '/',
    redirect: '/dashboard',
  },
  {
    name: 'dashboard',
    path: '/dashboard',
    component: './Dashboard',
    icon: 'dashboard',
  },
  {
    name: 'intelligent-search',
    path: '/intelligent-search',
    component: './Msds/IntelligentSearch',
    icon: 'search',
    routes: [
      {
        path: '/intelligent-search',
        redirect: '/intelligent-search/index',
      },
      {
        path: '/intelligent-search/index',
        component: './Msds/IntelligentSearch',
      },
    ],
  },
  {
    path: '*',
    layout: false,
    component: './404',
  },
  {
    path: '/user',
    layout: false,
    routes: [
      {
        name: 'login',
        path: '/user/login',
        component: './User/Login',
      },
    ],
  },
  {
    path: '/test',
    layout: false,
    component: './Test',
  },
  {
    path: '/account',
    routes: [
      {
        name: 'acenter',
        path: '/account/center',
        component: './User/Center',
      },
      {
        name: 'asettings',
        path: '/account/settings',
        component: './User/Settings',
      },
      {
        name: '常见问题管理',
        path: '/account/faq',
        component: './Msds/Faq',
      },
      {
        name: '意见反馈管理',
        path: '/account/feedback',
        component: './Msds/Feedback',
      },
      {
        name: '关于我们管理',
        path: '/account/about',
        component: './Msds/About',
      },
    ],
  },
  {
    name: 'system',
    path: '/system',
    routes: [
      // 与后端 sys_menu 下发的 path 保持一致，避免动态菜单注入失败时该分组落到 404
      {
        name: '用户管理',
        path: '/system/user',
        component: './System/User',
      },
      {
        name: '角色管理',
        path: '/system/role',
        component: './System/Role',
      },
      {
        name: '部门管理',
        path: '/system/dept',
        component: './System/Dept',
      },
      {
        name: '岗位管理',
        path: '/system/post',
        component: './System/Post',
      },
      {
        name: '字典管理',
        path: '/system/dict',
        component: './System/Dict',
      },
      {
        name: '参数设置',
        path: '/system/config',
        component: './System/Config',
      },
      {
        name: '通知公告',
        path: '/system/notice',
        component: './System/Notice',
      },
      {
        name: 'menu',
        path: '/system/menu',
        component: './System/Menu',
      },
      {
        name: '字典数据',
        path: '/system/dict-data/index/:id',
        component: './System/DictData',
      },
      {
        name: '分配用户',
        path: '/system/role-auth/user/:id',
        component: './System/Role/authUser',
      },
      // 与后端 sys_menu 下发的 path 保持一致（日志管理 108 → operlog/logininfor）
      {
        name: '日志管理',
        path: '/system/log',
        routes: [
          {
            path: '/system/log',
            redirect: '/system/log/operlog',
          },
          {
            name: '操作日志',
            path: '/system/log/operlog',
            component: './Monitor/Operlog',
          },
          {
            name: '登录日志',
            path: '/system/log/logininfor',
            component: './Monitor/Logininfor',
          },
        ],
      },
      {
        name: 'MSDS审计日志',
        path: '/system/auditlog',
        component: './System/AuditLog',
      },
      {
        name: 'MSDS审计统计',
        path: '/system/audit-statistics',
        component: './System/AuditStatistics',
      },

    ]
  },
  {
    name: 'workflow',
    path: '/workflow',
    icon: 'team',
    routes: [
      {
        name: '工作流看板',
        path: '/workflow/board',
        component: './Workflow/index',
      },
    ]
  },
  {
    name: 'monitor',
    path: '/monitor',
    routes: [
      {
        name: 'menu.monitor.online',
        path: '/monitor/online',
        component: './Monitor/Online',
      },
      {
        name: 'menu.monitor.job-log',
        path: '/monitor/job-log/index/:id',
        component: './Monitor/JobLog',
      },
    ]
  },
  {
    name: 'tool',
    path: '/tool',
    routes: [
      {
        name: '代码生成',
        path: '/tool/gen',
        component: './Tool/Gen/index',
      },
      {
        name: '导入表',
        path: '/tool/gen/import',
        component: './Tool/Gen/import',
      },
      {
        name: '编辑表',
        path: '/tool/gen/edit',
        component: './Tool/Gen/edit',
      },
    ]
  },
  {
    name: 'msds',
    path: '/msds',
    routes: [
      {
        name: 'MSDS管理',
        path: '/msds/main',
        component: './Msds/index',
      },
      // 危化品标签打印已重组为一级目录「危化品标签」，路由见下方 /label 分组
      // 新增：数据分析报告
      {
        name: '数据分析',
        path: '/msds/analytics',
        component: './Analytics/DataReport',
        icon: 'barChart',
      },
      // 新增：我的收藏（当前用户收藏的 MSDS 文档）
      {
        name: '我的收藏',
        path: '/msds/favorite',
        component: './Msds/Favorite',
        icon: 'star',
      },
      // 新增：热门搜索词条维护
      {
        name: '搜索词条',
        path: '/msds/suggestion',
        component: './Msds/Suggestion',
        icon: 'profile',
      },
      // 会员订阅 / 套餐 / 支付订单已重组为一级目录「会员与套餐管理」，
      // 路由见下方 /member 分组（必须与后端 sys_menu 下发的 path 拼接一致）
      // 新增：MSDS 预览页面路由
      {
        name: 'MSDS预览',
        path: '/msds/preview',
        component: './Msds/Preview',
      },
      // 新增：智能搜索页面路由
      {
        name: '智能搜索',
        path: '/msds/search',
        component: './Msds/IntelligentSearch',
        icon: 'search',
      },
      // 新增：AI 智能解析录入
      {
        name: 'AI 智能解析',
        path: '/msds/ai-import',
        component: './Msds/AiImport',
        icon: 'robot',
      },
      // MSDS详情页面路由
      {
        name: 'MSDS详情',
        path: '/msds/detail/:id',
        component: './Msds/Detail',
        hideInMenu: true,
      },
    ]
  },
  {
    // 危化品标签（GB 15258-2009）一级目录：下挂 4 个子模块
    // 路径必须与后端 sys_menu 下发的 path 拼接结果一致，
    // 否则菜单点击后匹配不到路由（历史踩坑：菜单有子菜单会被当目录渲染 → 404）
    name: 'label',
    path: '/label',
    icon: 'printer',
    routes: [
      {
        path: '/label',
        redirect: '/label/workbench',
      },
      // 标签打印工作台（装配法定要素 + 预览 + 浏览器打印）
      {
        name: 'label-workbench',
        path: '/label/workbench',
        component: './Msds/Label',
        icon: 'printer',
      },
      // 标签模板（系统内置 GB15258 标准式样）
      {
        name: 'label-template',
        path: '/label/template',
        component: './Msds/LabelTemplate',
        icon: 'table',
      },
      // 法规要素补录（批量推导 + 人工确认）
      {
        name: 'label-element',
        path: '/label/element',
        component: './Msds/LabelElement',
        icon: 'edit',
      },
      // 标签打印记录（审计留痕）
      {
        name: 'label-log',
        path: '/label/log',
        component: './Msds/LabelLog',
        icon: 'history',
      },
      // 标签 PDF 归档与批量拼版（P2）
      {
        name: 'label-pdf',
        path: '/label/pdf',
        component: './Msds/LabelPdf',
        icon: 'documentation',
      },
      // 企业档案（GB 15258-2009 4.2.8 / 4.2.9 生产者标识与批量回填）
      {
        name: 'label-supplier',
        path: '/label/supplier',
        component: './Msds/LabelSupplier',
        icon: 'build',
      },
    ]
  },
  {
    // 配伍禁忌（一级目录）：分析工作台 / 分析记录 / 配存规则库
    // 路径必须与后端 sys_menu 下发的 path 拼接结果一致（menu_id 2500-2503）
    name: 'compatibility',
    path: '/compatibility',
    icon: 'experiment',
    routes: [
      {
        path: '/compatibility',
        redirect: '/compatibility/workbench',
      },
      {
        name: 'compat-workbench',
        path: '/compatibility/workbench',
        component: './Msds/Compatibility',
        icon: 'experiment',
      },
      {
        name: 'compat-history',
        path: '/compatibility/history',
        component: './Msds/CompatibilityHistory',
        icon: 'history',
      },
      {
        name: 'compat-rule',
        path: '/compatibility/rule',
        component: './Msds/CompatibilityRule',
        icon: 'table',
      },
      {
        // 危化品仓储台账（房间-柜-层-位真实落位）；菜单挂在配伍目录 2500 下
        name: 'storage-ledger',
        path: '/compatibility/ledger',
        component: './Msds/StorageLedger',
        icon: 'database',
      },
      {
        name: 'storage-map',
        path: '/compatibility/map',
        component: './Msds/StorageMap',
        icon: 'apps',
      },
      {
        name: 'storage-audit',
        path: '/compatibility/audit',
        component: './Msds/StorageAudit',
        icon: 'safety-certificate',
      },
    ]
  },
  {
    // 会员与套餐管理（一级目录）：会员订阅 / 套餐 / 支付订单
    // 路径必须与后端 sys_menu 下发的 path 拼接结果一致，
    // 否则菜单点击后匹配不到路由（历史踩坑：菜单有子菜单会被当目录渲染 → 404）
    name: 'member',
    path: '/member',
    icon: 'crown',
    routes: [
      {
        path: '/member',
        redirect: '/member/subscription',
      },
      // 会员订阅与续费管理
      {
        name: '会员管理',
        path: '/member/subscription',
        component: './Msds/Subscription',
        icon: 'money',
      },
      // 会员套餐与价格维护（支付金额以套餐表为准）
      {
        name: '套餐管理',
        path: '/member/plan',
        component: './Msds/Plan',
        icon: 'tags',
      },
      // 会员支付订单与退款
      {
        name: '支付订单',
        path: '/member/payment',
        component: './Msds/Payment',
        icon: 'shopping-cart',
      },
    ]
  },
];
