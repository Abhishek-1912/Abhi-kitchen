import { keepPreviousData, useInfiniteQuery, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { ApiClient } from './client';
import type * as T from './types';

export function useHealth(client: Pick<ApiClient, 'getHealth'>) {
  return useQuery({ queryKey: ['health'], queryFn: () => client.getHealth(), refetchInterval: 10_000, retry: false });
}

/** Cache keys. Everything under `mine` belongs to the signed-in customer and is dropped at sign-out. */
export const keys = {
  settings: ['settings'] as const,
  categories: ['categories'] as const,
  banners: ['banners'] as const,
  menu: ['menu'] as const,
  item: (id: string) => ['menu', 'item', id] as const,
  mine: ['mine'] as const,
  profile: ['mine', 'profile'] as const,
  consent: ['mine', 'consent'] as const,
  cart: ['mine', 'cart'] as const,
  quote: ['mine', 'quote'] as const,
  offers: ['mine', 'offers'] as const,
  addresses: ['mine', 'addresses'] as const,
  orders: ['mine', 'orders'] as const,
  order: (id: string) => ['mine', 'orders', 'detail', id] as const,
  tracking: (id: string) => ['mine', 'tracking', id] as const,
  deliveryCode: (id: string) => ['mine', 'deliveryCode', id] as const,
  reviews: ['mine', 'reviews'] as const,
  notifications: ['mine', 'notifications'] as const,
  partner: ['mine', 'partner'] as const,
  jobs: ['mine', 'jobs'] as const,
  job: (id: string) => ['mine', 'jobs', 'detail', id] as const,
  pastDeliveries: ['mine', 'pastDeliveries'] as const,
};

const PAGE_SIZE = 20;

const nextPage = <I>(last: T.Page<I>) => ((last.page + 1) * last.size < last.total ? last.page + 1 : undefined);

function usePages<I>(key: readonly unknown[], load: (page: number) => Promise<T.Page<I>>, enabled = true) {
  return useInfiniteQuery({
    queryKey: key,
    queryFn: ({ pageParam }) => load(pageParam),
    initialPageParam: 0,
    getNextPageParam: nextPage<I>,
    enabled,
  });
}

export const useSettings = (api: ApiClient) =>
  useQuery({ queryKey: keys.settings, queryFn: api.settings.public, refetchInterval: 60_000 });
export const useCategories = (api: ApiClient) => useQuery({ queryKey: keys.categories, queryFn: api.menu.categories });
export const useBanners = (api: ApiClient) => useQuery({ queryKey: keys.banners, queryFn: api.menu.banners });

export const useDishes = (api: ApiClient, filters: Parameters<ApiClient['menu']['list']>[0]) =>
  useQuery({ queryKey: [...keys.menu, 'list', filters], queryFn: () => api.menu.list(filters) });

/** The whole menu, one category, or a search, loaded a page at a time. */
export const useDishPages = (api: ApiClient, filters: { category?: string; veg?: boolean; q?: string }, enabled = true) =>
  usePages(
    [...keys.menu, 'pages', filters],
    (page) =>
      filters.q
        ? api.menu.search(filters.q, { veg: filters.veg, page, size: PAGE_SIZE })
        : api.menu.list({ category: filters.category, veg: filters.veg, page, size: PAGE_SIZE }),
    enabled,
  );

export const useDish = (api: ApiClient, id: string) =>
  useQuery({ queryKey: keys.item(id), queryFn: () => api.menu.item(id) });

export const useProfile = (api: ApiClient) => useQuery({ queryKey: keys.profile, queryFn: api.profile.get });
export const useConsent = (api: ApiClient) => useQuery({ queryKey: keys.consent, queryFn: api.notifications.consent });
export const useCart = (api: ApiClient) => useQuery({ queryKey: keys.cart, queryFn: api.cart.get });
export const useOffers = (api: ApiClient) => useQuery({ queryKey: keys.offers, queryFn: api.coupons.available });
export const useAddresses = (api: ApiClient) => useQuery({ queryKey: keys.addresses, queryFn: api.addresses.list });

/** The server's price for the cart. It changes with the cart, so the cart's contents are part of the key. */
export const useQuote = (api: ApiClient, input: { addressId?: string; couponCode?: string }, cartStamp: string, enabled = true) =>
  useQuery({
    queryKey: [...keys.quote, input, cartStamp],
    queryFn: () => api.orders.quote(input),
    enabled,
    retry: false,
    staleTime: 0,
    placeholderData: keepPreviousData,
  });

/** Every change returns the new cart, which replaces the cached one without a second request. */
export function useCartChange<V>(api: ApiClient, change: (api: ApiClient, variables: V) => Promise<T.Cart | void>) {
  const queries = useQueryClient();
  return useMutation({
    mutationFn: (variables: V) => change(api, variables),
    onSuccess: (cart) => {
      if (cart) queries.setQueryData(keys.cart, cart);
      else return queries.invalidateQueries({ queryKey: keys.cart });
    },
    onError: () => queries.invalidateQueries({ queryKey: keys.cart }),
  });
}

export const useOrderPages = (api: ApiClient, group: T.OrderGroup) =>
  useInfiniteQuery({
    queryKey: [...keys.orders, 'list', group],
    queryFn: ({ pageParam }) => api.orders.list({ group, page: pageParam, size: PAGE_SIZE }),
    initialPageParam: 0,
    getNextPageParam: nextPage<T.OrderSummary>,
    refetchInterval: group === 'active' ? 20_000 : false,
  });

const FINISHED: T.OrderStatus[] = ['DELIVERED', 'CANCELLED', 'REJECTED', 'REFUNDED'];

export const useOrder = (api: ApiClient, id: string) =>
  useQuery({
    queryKey: keys.order(id),
    queryFn: () => api.orders.get(id),
    refetchInterval: (query) => (query.state.data && FINISHED.includes(query.state.data.status) ? false : 20_000),
  });

/** Polled as well as pushed, so tracking still moves when the live connection drops. */
export const useTracking = (api: ApiClient, id: string, everyMs: number | false) =>
  useQuery({ queryKey: keys.tracking(id), queryFn: () => api.orders.tracking(id), refetchInterval: everyMs });

export const useDeliveryCode = (api: ApiClient, id: string, enabled: boolean) =>
  useQuery({
    queryKey: keys.deliveryCode(id),
    queryFn: () => api.orders.deliveryCode(id),
    enabled,
    gcTime: 0,
  });

export const useReviewPages = (api: ApiClient) => usePages(keys.reviews, (page) => api.reviews.mine(page, PAGE_SIZE));

export const useNotificationPages = (api: ApiClient) =>
  usePages(keys.notifications, (page) => api.notifications.list(page, PAGE_SIZE));

export const useLatestNotifications = (api: ApiClient) =>
  useQuery({
    queryKey: [...keys.notifications, 'latest'],
    queryFn: () => api.notifications.list(0, PAGE_SIZE),
    refetchInterval: 30_000,
  });

// ----- delivery partner -----

/** There is no push yet, so new deliveries and changes made by the kitchen are found by asking often. */
const JOB_POLL_MS = 10_000;

export const useDeliveryProfile = (api: ApiClient) =>
  useQuery({ queryKey: keys.partner, queryFn: api.delivery.profile, refetchInterval: 30_000 });

export const useJobs = (api: ApiClient, enabled = true) =>
  useQuery({ queryKey: keys.jobs, queryFn: api.delivery.assignments, enabled, refetchInterval: JOB_POLL_MS });

export const useJob = (api: ApiClient, id: string) =>
  useQuery({ queryKey: keys.job(id), queryFn: () => api.delivery.assignment(id), refetchInterval: JOB_POLL_MS });

export const usePastDeliveries = (api: ApiClient) =>
  usePages(keys.pastDeliveries, (page) => api.delivery.history(page, PAGE_SIZE));
