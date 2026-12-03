import type { Options } from './client';
import type * as T from './types';

type Request = <R>(path: string, options?: Options) => Promise<R>;

const ROOT = '/api/v1/admin';
const id = encodeURIComponent;

/** What the admin dashboard and the kitchen board ask of the server (PRD 8). The server checks the role. */
export function adminEndpoints(request: Request) {
  const get = <R>(path: string, query?: Options['query']) => request<R>(`${ROOT}${path}`, { query });
  const send = <R = void>(method: NonNullable<Options['method']>, path: string, body?: unknown) =>
    request<R>(`${ROOT}${path}`, { method, body });

  return {
    dashboard: () => get<T.Dashboard>('/dashboard'),

    orders: (filters: { status?: T.OrderStatus; from?: string; to?: string; page?: number; size?: number } = {}) =>
      get<T.Page<T.StaffOrder>>('/orders', filters),
    order: (orderId: string) => get<T.StaffOrder>(`/orders/${id(orderId)}`),
    kitchenBoard: () => get<T.StaffOrder[]>('/kitchen/orders'),
    setOrderStatus: (orderId: string, status: T.OrderStatus, reason?: string) =>
      send<T.StaffOrder>('PUT', `/orders/${id(orderId)}/status`, { status, reason }),
    cancelOrder: (orderId: string, reason: string) => send<T.StaffOrder>('POST', `/orders/${id(orderId)}/cancel`, { reason }),
    assignDelivery: (orderId: string, partnerId: string, earning?: string) =>
      send('POST', `/orders/${id(orderId)}/assign-delivery`, { partnerId, earning }),
    cancelDelivery: (orderId: string, reason: string) => send('POST', `/orders/${id(orderId)}/cancel-delivery`, { reason }),
    deliveryFailed: (orderId: string, reason: string) => send('POST', `/orders/${id(orderId)}/delivery-failed`, { reason }),

    categories: () => get<T.Category[]>('/categories'),
    saveCategory: (input: T.CategoryInput, categoryId?: string) =>
      send<T.Category>(categoryId ? 'PUT' : 'POST', categoryId ? `/categories/${id(categoryId)}` : '/categories', input),
    removeCategory: (categoryId: string) => send('DELETE', `/categories/${id(categoryId)}`),
    foodItems: (page = 0, size = 50) => get<T.Page<T.FoodItemDetail>>('/food-items', { page, size }),
    saveFoodItem: (input: T.FoodItemInput, itemId?: string) =>
      send<T.FoodItemDetail>(itemId ? 'PUT' : 'POST', itemId ? `/food-items/${id(itemId)}` : '/food-items', input),
    setAvailability: (itemId: string, available: boolean) => send('PATCH', `/food-items/${id(itemId)}/availability`, { available }),
    removeFoodItem: (itemId: string) => send('DELETE', `/food-items/${id(itemId)}`),
    addonGroups: () => get<T.AddonGroup[]>('/addons'),
    saveAddonGroup: (input: { name: string; minSelect: number; maxSelect: number }, groupId?: string) =>
      send<T.AddonGroup>(groupId ? 'PUT' : 'POST', groupId ? `/addon-groups/${id(groupId)}` : '/addon-groups', input),
    saveAddon: (input: { groupId: string; name: string; price: string; active: boolean }, addonId?: string) =>
      send<T.Addon>(addonId ? 'PUT' : 'POST', addonId ? `/addons/${id(addonId)}` : '/addons', input),
    uploadImage: (file: Blob) => {
      const form = new FormData();
      form.append('file', file);
      return request<{ url: string }>(`${ROOT}/uploads/images`, { method: 'POST', form });
    },

    customers: (q: string, page = 0) => get<T.Page<T.Customer>>('/customers', { q: q || undefined, page }),
    customer: (customerId: string, page = 0) => get<T.CustomerWithOrders>(`/customers/${id(customerId)}`, { page }),

    partners: (page = 0, size = 20) => get<T.Page<T.DeliveryPartner>>('/partners', { page, size }),
    createPartner: (input: T.NewPartner) => send<T.DeliveryPartner>('POST', '/partners', input),
    decidePartner: (partnerId: string, decision: 'APPROVED' | 'DECLINED') =>
      send<T.DeliveryPartner>('PUT', `/partners/${id(partnerId)}/approval`, { decision }),
    setPartnerActive: (partnerId: string, active: boolean) =>
      send<T.DeliveryPartner>('PATCH', `/partners/${id(partnerId)}/status`, { active }),
    partnerDeliveries: (partnerId: string, page = 0) => get<T.Page<T.Assignment>>(`/partners/${id(partnerId)}/deliveries`, { page }),

    coupons: () => get<T.Coupon[]>('/coupons'),
    saveCoupon: (input: T.CouponInput, couponId?: string) =>
      send<T.Coupon>(couponId ? 'PUT' : 'POST', couponId ? `/coupons/${id(couponId)}` : '/coupons', input),
    setCouponActive: (couponId: string, active: boolean) => send<T.Coupon>('PATCH', `/coupons/${id(couponId)}/status`, { active }),
    banners: () => get<T.Banner[]>('/banners'),
    saveBanner: (input: Omit<T.Banner, 'id'>, bannerId?: string) =>
      send<T.Banner>(bannerId ? 'PUT' : 'POST', bannerId ? `/banners/${id(bannerId)}` : '/banners', input),
    removeBanner: (bannerId: string) => send('DELETE', `/banners/${id(bannerId)}`),

    payments: (page = 0) => get<T.Page<T.AdminPayment>>('/payments', { page }),
    reconcileCash: (paymentId: string) => send('PATCH', `/payments/${id(paymentId)}/cod`, { reconciled: true }),
    refunds: (page = 0) => get<T.Page<T.Refund>>('/refunds', { page }),

    salesReport: (period: T.Period, groupBy: 'day' | 'week' | 'month') => get<T.SalesReport>('/reports/sales', { ...period, groupBy }),
    popularItems: (period: T.Period) => get<T.PopularItem[]>('/reports/popular-items', { ...period }),
    orderReport: (period: T.Period) => get<T.OrderReport>('/reports/orders', { ...period }),
    paymentReport: (period: T.Period) => get<T.PaymentReport>('/reports/payments', { ...period }),
    deliveryReport: (period: T.Period) => get<T.PartnerReport[]>('/reports/delivery', { ...period }),

    settings: () => get<T.KitchenSettings>('/settings'),
    saveSettings: (input: T.KitchenSettings) => send<T.KitchenSettings>('PUT', '/settings', input),
    staff: () => get<T.StaffMember[]>('/staff'),
    createStaff: (input: T.NewStaff) => send<T.StaffMember>('POST', '/staff', input),
    updateStaff: (staffId: string, change: { active: boolean; canAcceptRejectOrders: boolean }) =>
      send<T.StaffMember>('PUT', `/staff/${id(staffId)}`, change),
  };
}
