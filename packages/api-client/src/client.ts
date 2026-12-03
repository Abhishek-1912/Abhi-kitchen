import { adminEndpoints } from './admin';
import type * as T from './types';

/** The single error shape returned by the backend (PRD 14.10). Status 0 means the server was not reached. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
    readonly fieldErrors: Record<string, string> = {},
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

export interface Health {
  status: string;
}

/** Supplies the access token, and one new one when the server says it has expired. */
export interface AuthProvider {
  getAccessToken(): string | null;
  refresh(): Promise<string | null>;
}

type Query = Record<string, string | number | boolean | undefined>;

export interface Options {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
  body?: unknown;
  /** A file upload; the browser writes its own content type for it. */
  form?: FormData;
  query?: Query;
  headers?: Record<string, string>;
  /** Sign-in calls carry no token, so a 401 from them is an answer, not an expired session. */
  anonymous?: boolean;
}

const TIMEOUT_MS = 20_000;

function queryString(query: Query = {}): string {
  const parts = Object.entries(query)
    .filter(([, value]) => value !== undefined)
    .map(([key, value]) => `${key}=${encodeURIComponent(String(value))}`);
  return parts.length ? `?${parts.join('&')}` : '';
}

const id = encodeURIComponent;

export function createApiClient(
  baseUrl: string,
  fetchFn: typeof fetch = (...args) => fetch(...args),
  auth?: AuthProvider,
) {
  const root = baseUrl.replace(/\/+$/, '');

  async function send(path: string, options: Options, token: string | null): Promise<Response> {
    const headers: Record<string, string> = { Accept: 'application/json', ...options.headers };
    if (options.body !== undefined) headers['Content-Type'] = 'application/json';
    if (token) headers.Authorization = `Bearer ${token}`;
    const abort = new AbortController();
    const timer = setTimeout(() => abort.abort(), TIMEOUT_MS);
    try {
      return await fetchFn(`${root}${path}${queryString(options.query)}`, {
        method: options.method ?? 'GET',
        headers,
        body: options.form ?? (options.body === undefined ? undefined : JSON.stringify(options.body)),
        signal: abort.signal,
      });
    } catch {
      throw new ApiError(0, 'NETWORK', 'Cannot reach the server. Check your connection and try again.');
    } finally {
      clearTimeout(timer);
    }
  }

  async function request<R>(path: string, options: Options = {}): Promise<R> {
    const token = options.anonymous ? null : (auth?.getAccessToken() ?? null);
    let response = await send(path, options, token);
    if (response.status === 401 && auth && !options.anonymous) {
      const renewed = await auth.refresh();
      if (renewed) response = await send(path, options, renewed);
    }
    const text = await response.text();
    let body: any = null;
    try {
      body = text ? JSON.parse(text) : null;
    } catch {
      // A proxy or crash page is not JSON; the status below still says what happened.
    }
    if (!response.ok) {
      throw new ApiError(
        response.status,
        body?.code ?? 'UNKNOWN',
        body?.message ?? `Request failed with status ${response.status}`,
        body?.fieldErrors,
      );
    }
    return (body ?? undefined) as R;
  }

  const post = <R>(path: string, body?: unknown, extra: Options = {}) => request<R>(path, { method: 'POST', body, ...extra });
  const put = <R>(path: string, body?: unknown) => request<R>(path, { method: 'PUT', body });
  const remove = <R = void>(path: string) => request<R>(path, { method: 'DELETE' });
  const anonymous = { anonymous: true };
  const V1 = '/api/v1';

  return {
    baseUrl: root,
    getHealth: () => request<Health>('/actuator/health', anonymous),
    auth: {
      sendOtp: (channel: T.ContactChannel, destination: string) =>
        post<T.CodeSent>(`${V1}/auth/send-otp`, { channel, destination }, anonymous),
      verifyOtp: (channel: T.ContactChannel, destination: string, code: string) =>
        post<T.AuthResult>(`${V1}/auth/verify-otp`, { channel, destination, code }, anonymous),
      register: (input: { registrationToken: string; name: string; phone?: string; email?: string }) =>
        post<T.AuthResult>(`${V1}/auth/register`, input, anonymous),
      /** Without a token the server reads the admin web app's cookie. */
      refresh: (refreshToken?: string) => post<T.AuthResult>(`${V1}/auth/refresh`, { refreshToken }, anonymous),
      logout: (refreshToken?: string) => post<void>(`${V1}/auth/logout`, { refreshToken }, anonymous),
      /** Admin and kitchen staff. */
      login: (email: string, password: string) => post<T.AuthResult>(`${V1}/auth/login`, { email, password }, anonymous),
      me: () => request<T.Me>(`${V1}/auth/me`),
    },
    profile: {
      get: () => request<T.UserAccount>(`${V1}/customers/profile`),
      update: (input: { name: string; phone: string; email?: string }) => put<T.UserAccount>(`${V1}/customers/profile`, input),
      remove: () => remove(`${V1}/customers/profile`),
      sendContactCode: (channel: T.ContactChannel, destination: string) =>
        post<T.CodeSent>(`${V1}/customers/profile/contact/send-otp`, { channel, destination }),
      verifyContactCode: (channel: T.ContactChannel, destination: string, code: string) =>
        post<T.UserAccount>(`${V1}/customers/profile/contact/verify-otp`, { channel, destination, code }),
    },
    settings: { public: () => request<T.PublicSettings>(`${V1}/settings/public`) },
    menu: {
      categories: () => request<T.Category[]>(`${V1}/categories`),
      list: (filters: { category?: string; veg?: boolean; featured?: boolean; popular?: boolean; page?: number; size?: number }) =>
        request<T.Page<T.FoodItem>>(`${V1}/food-items`, { query: filters }),
      search: (q: string, filters: { veg?: boolean; page?: number; size?: number } = {}) =>
        request<T.Page<T.FoodItem>>(`${V1}/food-items/search`, { query: { q, ...filters } }),
      item: (itemId: string) => request<T.FoodItemDetail>(`${V1}/food-items/${id(itemId)}`),
      banners: () => request<T.Banner[]>(`${V1}/banners`),
    },
    coupons: {
      available: () => request<T.Offer[]>(`${V1}/coupons/available`),
      validate: (code: string) => post<T.CheckedCoupon>(`${V1}/coupons/validate`, { code }),
    },
    cart: {
      get: () => request<T.Cart>(`${V1}/cart`),
      add: (input: { foodItemId: string; quantity: number; addonIds: string[] }) => post<T.Cart>(`${V1}/cart/items`, input),
      change: (lineId: string, input: { quantity: number; addonIds: string[] }) => put<T.Cart>(`${V1}/cart/items/${id(lineId)}`, input),
      remove: (lineId: string) => remove<T.Cart>(`${V1}/cart/items/${id(lineId)}`),
      clear: () => remove(`${V1}/cart`),
    },
    addresses: {
      list: () => request<T.Address[]>(`${V1}/customers/addresses`),
      add: (input: T.AddressInput) => post<T.Address>(`${V1}/customers/addresses`, input),
      update: (addressId: string, input: T.AddressInput) => put<T.Address>(`${V1}/customers/addresses/${id(addressId)}`, input),
      remove: (addressId: string) => remove(`${V1}/customers/addresses/${id(addressId)}`),
      makeDefault: (addressId: string) => put<T.Address>(`${V1}/customers/addresses/${id(addressId)}/default`),
      check: (point: T.Place) => post<{ deliverable: boolean }>(`${V1}/customers/addresses/check`, point),
    },
    orders: {
      quote: (input: { addressId?: string; couponCode?: string }) => post<T.Quote>(`${V1}/orders/quote`, input),
      place: (input: T.PlaceOrder, idempotencyKey: string) =>
        post<T.OrderDetail>(`${V1}/orders`, input, { headers: { 'Idempotency-Key': idempotencyKey } }),
      list: (filters: { group?: T.OrderGroup; page?: number; size?: number }) =>
        request<T.Page<T.OrderSummary>>(`${V1}/orders`, { query: filters }),
      get: (orderId: string) => request<T.OrderDetail>(`${V1}/orders/${id(orderId)}`),
      cancel: (orderId: string, reason?: string) => post<T.OrderDetail>(`${V1}/orders/${id(orderId)}/cancel`, { reason }),
      reorder: (orderId: string) => post<T.Reordered>(`${V1}/orders/${id(orderId)}/reorder`),
      deliveryCode: (orderId: string) => request<{ otp: string }>(`${V1}/orders/${id(orderId)}/delivery-otp`),
      tracking: (orderId: string) => request<T.Tracking>(`${V1}/orders/${id(orderId)}/tracking`),
      review: (orderId: string, input: { rating: number; comment?: string }) =>
        post<T.Review>(`${V1}/orders/${id(orderId)}/review`, input),
    },
    delivery: {
      profile: () => request<T.DeliveryPartner>(`${V1}/delivery/profile`),
      setAvailability: (online: boolean) => put<T.DeliveryPartner>(`${V1}/delivery/availability`, { online }),
      assignments: () => request<T.Job[]>(`${V1}/delivery/assignments`),
      assignment: (assignmentId: string) => request<T.Job>(`${V1}/delivery/assignments/${id(assignmentId)}`),
      accept: (assignmentId: string) => post<T.Job>(`${V1}/delivery/assignments/${id(assignmentId)}/accept`),
      reject: (assignmentId: string, reason: string) => post<void>(`${V1}/delivery/assignments/${id(assignmentId)}/reject`, { reason }),
      pickup: (assignmentId: string) => post<T.Job>(`${V1}/delivery/assignments/${id(assignmentId)}/pickup`),
      startTrip: (assignmentId: string) => post<T.Job>(`${V1}/delivery/assignments/${id(assignmentId)}/start-trip`),
      cashCollected: (assignmentId: string) => post<T.Job>(`${V1}/delivery/assignments/${id(assignmentId)}/cod-collected`),
      complete: (assignmentId: string, otp: string) => post<T.Job>(`${V1}/delivery/assignments/${id(assignmentId)}/complete`, { otp }),
      history: (page = 0, size = 20) => request<T.Page<T.PastDelivery>>(`${V1}/delivery/history`, { query: { page, size } }),
      sendLocation: (point: T.LocationPoint) => post<void>(`${V1}/delivery/location`, point),
    },
    admin: adminEndpoints(request),
    reviews: { mine: (page = 0, size = 20) => request<T.Page<T.Review>>(`${V1}/reviews/me`, { query: { page, size } }) },
    notifications: {
      list: (page = 0, size = 20) => request<T.Page<T.Notification>>(`${V1}/notifications`, { query: { page, size } }),
      markRead: (notificationId: string) => put<T.Notification>(`${V1}/notifications/${id(notificationId)}/read`),
      consent: () => request<{ promotional: boolean }>(`${V1}/notifications/consent`),
      setConsent: (promotional: boolean) => put<{ promotional: boolean }>(`${V1}/notifications/consent`, { promotional }),
    },
  };
}

export type ApiClient = ReturnType<typeof createApiClient>;
