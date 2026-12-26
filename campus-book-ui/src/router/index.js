import { createRouter, createWebHistory } from 'vue-router'
import { getStoredUserType, canVisit, firstPage, sessionInfo } from '@/utils/auth'

const routes = [
    {
        path: '/login',
        name: 'Login',
        component: () => import('@/views/login/index.vue')
    },
    {
        path: '/backend/login',
        name: 'BackendLogin',
        component: () => import('@/views/backend/Login.vue')
    },
    // 管理后台
    {
        path: '/admin',
        name: 'AdminLayout',
        component: () => import('@/layout/AdminLayout.vue'),
        redirect: '/admin/user',
        meta: { requiresAdmin: true },
        children: [
            { path: 'team', name: 'adminTeam', component: () => import('@/views/backend/Team.vue'), meta: { title: '角色与子账号' } },
            { path: 'circles', name: 'AdminCircles', component: () => import('@/views/admin/circles/index.vue'), meta: { title: '圈子治理' } },
            {
                path: 'user',
                name: 'AdminUser',
                component: () => import('@/views/admin/user/index.vue'),
                meta: { title: '用户与权限管理' }
            },
            {
                path: 'config/announcement',
                name: 'AdminAnnouncement',
                component: () => import('@/views/admin/config/Announcement.vue'),
                meta: { title: '公告管理' }
            },
            {
                path: 'config/banner',
                name: 'AdminBanner',
                component: () => import('@/views/admin/config/Banner.vue'),
                meta: { title: ' 轮播图管理' }
            },
            {
                path: 'config/category',
                name: 'AdminCategory',
                component: () => import('@/views/admin/config/Category.vue'),
                meta: { title: '分类管理' }
            },
            {
                path: 'book',
                name: 'AdminBook',
                component: () => import('@/views/admin/book/index.vue'),
                meta: { title: '书籍管理' }
            },
            {
                path: 'order',
                name: 'AdminOrder',
                component: () => import('@/views/admin/order/index.vue'),
                meta: { title: '订单管理' }
            },
            {
                path: 'interact',
                name: 'AdminInteract',
                component: () => import('@/views/admin/interact/index.vue'),
                meta: { title: '内容管理' }
            },
            {
                path: 'feedback',
                name: 'AdminFeedback',
                component: () => import('@/views/admin/feedback/index.vue'),
                meta: { title: '工单与审批管理' }
            },
            {
                path: 'chat',
                name: 'AdminChat',
                component: () => import('@/views/admin/chat/index.vue'),
                meta: { title: '在线客服' }
            },
            {
                path: 'dashboard',
                name: 'AdminDashboard',
                component: () => import('@/views/admin/dashboard/index.vue'),
                meta: { title: '数据看板' }
            }
        ]
    },
    {
        path: '/seller',
        name: 'SellerLayout',
        component: () => import('@/layout/SellerLayout.vue'),
        redirect: '/seller/dashboard',
        meta: { requiresSeller: true },
        children: [
            { path: 'team', name: 'sellerTeam', component: () => import('@/views/backend/Team.vue'), meta: { title: '角色与子账号' } },
            {
                path: 'dashboard',
                name: 'SellerDashboard',
                component: () => import('@/views/seller/dashboard/index.vue'),
                meta: { title: '数据看板' }
            },
            {
                path: 'book',
                name: 'SellerBook',
                component: () => import('@/views/seller/book/index.vue'),
                meta: { title: '书籍管理' }
            },
            {
                path: 'order',
                name: 'SellerOrder',
                component: () => import('@/views/seller/order/index.vue'),
                meta: { title: '订单中心' }
            },
            {
                path: 'chat',
                name: 'SellerChat',
                component: () => import('@/views/seller/chat/index.vue'),
                meta: { title: '客户服务' }
            },
            {
                path: 'interact',
                name: 'SellerInteract',
                component: () => import('@/views/seller/interact/index.vue'),
                meta: { title: '内容管理' }
            }
        ]
    },
    // 商城用户端路由
    {
        path: '/',
        name: 'Layout',
        component: () => import('@/layout/index.vue'),
        redirect: '/mall',
        children: [
            { path: 'circles', name: 'Circles', component: () => import('@/views/circles/index.vue'), meta: { title: '校园书友圈' } },
            {
                path: 'mall',
                name: 'Mall',
                component: () => import('@/views/mall/index.vue')
            },
            {
                path: 'publish',
                name: 'Publish',
                component: () => import('@/views/publish/index.vue')
            },
            {
                path: 'book/:id',
                name: 'BookDetail',
                component: () => import('@/views/mall/detail.vue')
            },
            {
                path: 'order',
                name: 'OrderIndex',
                component: () => import('@/views/order/index.vue')
            },
            {
                path: 'order/:id',
                name: 'OrderDetail',
                component: () => import('@/views/order/detail.vue')
            },
            {
                path: 'profile:id?',
                name: 'Profile',
                component: () => import('@/views/profile/index.vue')
            },
            {
                path: 'user/:id',
                name: 'PublicProfile',
                component: () => import('@/views/profile/index.vue')
            },
            {
                path: 'message',
                name: 'Message',
                component: () => import('@/views/message/index.vue')
            },
            {
                path: 'favorite',
                name: 'Favorite',
                component: () => import('@/views/favorite/index.vue')
            },
            {
                path: '/settings',
                name: 'Settings',
                component: () => import('@/views/settings/index.vue'),
                meta: { title: '设置中心' }
            },
            {
                path: '/library',
                name: 'Library',
                component: () => import('@/views/library/index.vue'),
                meta: {
                    title: '我的电子书库',
                    requiresAuth: true // 只有登录用户才能访问自己的书库
                }
            },
            {
                path: '/space',
                name: 'MySpace',
                component: () => import('@/views/space/SpaceIndex.vue'),
                meta: {
                    requiresAuth: true,
                    title: '我的空间'
                }
            }
        ]
    }
]

const router = createRouter({
    history: createWebHistory(),
    routes
})

// 游客模式白名单与路由守卫
const whiteList = ['/login', '/backend/login', '/mall']

// 全局前置守卫
router.beforeEach(to => {
    const token = localStorage.getItem('token')
    const backend = /^\/(admin|seller)(\/|$)/.test(to.path)
    const guest = whiteList.includes(to.path) || to.path.startsWith('/book/') || to.path.startsWith('/user/')
    if (!token) {
        if (backend) return { path: '/backend/login', query: { redirect: to.fullPath } }
        return guest || '/login'
    }
    const info = sessionInfo()
    if (info.memberId && !canVisit(to.path, info)) return firstPage(info)
    if (to.path === '/login') return '/mall'
    if (to.path === '/backend/login' && [1,2].includes(getStoredUserType())) return firstPage(info)
    if (backend && !canVisit(to.path, info)) return { path: '/backend/login', query: { redirect: to.fullPath } }
    return true
})

export default router
