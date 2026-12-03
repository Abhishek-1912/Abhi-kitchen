/** Shapes returned by the backend. Money is always a string of rupees with two decimals; apps never add it up. */
export type Money = string;

export type ContactChannel = 'MOBILE' | 'EMAIL';
export type PaymentMethod = 'UPI' | 'CARD' | 'COD';
export type OrderStatus =
  | 'PENDING_PAYMENT'
  | 'PLACED'
  | 'ACCEPTED'
  | 'REJECTED'
  | 'PREPARING'
  | 'READY_FOR_PICKUP'
  | 'DELIVERY_ASSIGNED'
  | 'PICKED_UP'
  | 'OUT_FOR_DELIVERY'
  | 'DELIVERED'
  | 'CANCELLED'
  | 'REFUND_PENDING'
  | 'REFUNDED';
export type OrderGroup = 'active' | 'completed' | 'cancelled';

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}

export interface UserAccount {
  id: string;
  name: string;
  phone: string;
  phoneVerified: boolean;
  email: string | null;
  emailVerified: boolean;
  role: 'CUSTOMER' | 'ADMIN' | 'KITCHEN_STAFF' | 'DELIVERY_PARTNER';
  active: boolean;
}

export interface CodeSent {
  resendAfterSeconds: number;
  expiresInSeconds: number;
}

/** After a code is checked: either a signed-in session, or a token that lets a new customer register. */
export interface AuthResult {
  registered?: boolean;
  accessToken?: string;
  expiresInSeconds?: number;
  refreshToken?: string;
  registrationToken?: string;
  user?: UserAccount;
}

export interface PublicSettings {
  configured: boolean;
  open: boolean;
  temporarilyClosed: boolean;
  openingTime: string | null;
  closingTime: string | null;
  minOrderValue: Money | null;
  deliveryCharge: Money | null;
  freeDeliveryThreshold: Money | null;
  avgPrepTimeMin: number | null;
  supportPhone: string | null;
  supportEmail: string | null;
}

export interface Category {
  id: string;
  name: string;
  imageUrl: string | null;
  active: boolean;
  sortOrder: number;
}

export interface FoodItem {
  id: string;
  categoryId: string;
  name: string;
  description: string | null;
  price: Money;
  imageUrl: string | null;
  veg: boolean;
  available: boolean;
  preparationTimeMin: number;
  featured: boolean;
}

export interface Addon {
  id: string;
  groupId: string;
  name: string;
  price: Money;
  active: boolean;
}

export interface AddonGroup {
  id: string;
  name: string;
  minSelect: number;
  maxSelect: number;
  addons: Addon[];
}

export interface FoodItemDetail {
  item: FoodItem;
  addonGroups: AddonGroup[];
}

export interface Banner {
  id: string;
  title: string;
  imageUrl: string;
  active: boolean;
  sortOrder: number;
}

export interface Offer {
  code: string;
  discountType: 'PERCENTAGE' | 'FLAT';
  discountValue: Money;
  minOrderAmount: Money | null;
  maxDiscount: Money | null;
  expiryDate: string;
}

export interface CheckedCoupon {
  code: string;
  discount: Money;
  subtotal: Money;
}

export interface CartLine {
  id: string;
  foodItemId: string;
  name: string;
  imageUrl: string | null;
  quantity: number;
  addons: { id: string; name: string; price: Money }[];
  unitPrice: Money;
  lineTotal: Money;
  orderable: boolean;
  problem: string | null;
}

export interface Cart {
  items: CartLine[];
  itemCount: number;
  subtotal: Money;
  hasProblems: boolean;
}

export interface Reordered {
  cart: Cart;
  skipped: string[];
}

export interface AddressInput {
  label?: string;
  houseNo: string;
  street: string;
  landmark?: string;
  city: string;
  state: string;
  pincode: string;
  latitude: number;
  longitude: number;
  makeDefault?: boolean;
}

export interface Address {
  id: string;
  label: string | null;
  houseNo: string;
  street: string;
  landmark: string | null;
  address: string;
  city: string;
  state: string;
  pincode: string;
  latitude: number;
  longitude: number;
  isDefault: boolean;
  deliverable: boolean;
}

export interface Quote {
  subtotal: Money;
  discount: Money;
  tax: Money;
  deliveryFee: Money;
  total: Money;
  couponCode: string | null;
  kitchenOpen: boolean;
  paymentMethods: PaymentMethod[];
  avgPrepTimeMin: number | null;
}

export interface PlaceOrder {
  addressId: string;
  paymentMethod: PaymentMethod;
  couponCode?: string;
  instructions?: string;
}

export interface OrderSummary {
  id: string;
  orderNumber: string;
  status: OrderStatus;
  total: Money;
  items: string[];
  placedAt: string;
}

export interface Payment {
  id: string;
  orderId: string;
  provider: string;
  method: PaymentMethod;
  amount: Money;
  status: 'INITIATED' | 'AUTHORIZED' | 'CAPTURED' | 'FAILED' | 'REFUND_PENDING' | 'REFUNDED';
  codStatus: 'PENDING' | 'COLLECTED' | 'RECONCILED' | null;
  createdAt: string;
}

export interface OrderDetail {
  id: string;
  orderNumber: string;
  status: OrderStatus;
  paymentMethod: PaymentMethod;
  subtotal: Money;
  discount: Money;
  tax: Money;
  deliveryFee: Money;
  total: Money;
  instructions: string | null;
  reason: string | null;
  placedAt: string;
  items: {
    foodItemId: string;
    name: string;
    quantity: number;
    unitPrice: Money;
    lineTotal: Money;
    addons: { name: string; price: Money }[];
  }[];
  address: Omit<Address, 'id' | 'isDefault' | 'deliverable'>;
  history: { status: OrderStatus; reason: string | null; at: string }[];
  payment: Payment | null;
  canCancel: boolean;
}

export interface Position {
  latitude: number;
  longitude: number;
  accuracy: number | null;
  heading: number | null;
  recordedAt: string;
}

export interface Place {
  latitude: number;
  longitude: number;
}

export interface Tracking {
  orderId: string;
  orderStatus: OrderStatus;
  rider: { name: string; phone: string; deliveryStatus: string } | null;
  location: Position | null;
  pickup: Place | null;
  destination: Place | null;
}

export interface TrackingUpdate {
  type: 'STATUS' | 'LOCATION';
  orderId: string;
  orderStatus: OrderStatus | null;
  location: Position | null;
}

export interface Review {
  id: string;
  orderId: string;
  orderNumber: string | null;
  rating: number;
  comment: string | null;
  createdAt: string;
}

export interface Notification {
  id: string;
  type: string;
  title: string;
  message: string;
  orderId: string | null;
  read: boolean;
  createdAt: string;
}

// ----- delivery partner -----

export interface DeliveryPartner {
  id: string;
  name: string;
  phone: string;
  email: string | null;
  vehicleType: string;
  vehicleNumber: string | null;
  approvalStatus: 'PENDING' | 'APPROVED' | 'DECLINED';
  active: boolean;
  availability: 'ONLINE' | 'OFFLINE';
  onDelivery: boolean;
}

export type AssignmentStatus =
  | 'REQUESTED' | 'ACCEPTED' | 'PICKED_UP' | 'OUT_FOR_DELIVERY' | 'DELIVERED' | 'REJECTED' | 'CANCELLED' | 'FAILED';

/** The customer's name, phone, address and food are present only from acceptance until the delivery ends. */
export interface Job {
  id: string;
  orderId: string;
  orderNumber: string;
  status: AssignmentStatus;
  earning: string | null;
  paymentMethod: PaymentMethod;
  /** Null when nothing is to be collected at the door. */
  cashToCollect: string | null;
  pickup: { name: string; latitude: number; longitude: number; supportPhone: string | null } | null;
  area: string | null;
  customer: { id: string; name: string; phone: string } | null;
  address: Omit<Address, 'id' | 'isDefault' | 'deliverable'> | null;
  items: { foodItemId: string; name: string; quantity: number; addons: { name: string; price: string }[] }[] | null;
  instructions: string | null;
  assignedAt: string;
}

export interface PastDelivery {
  id: string;
  orderNumber: string;
  status: AssignmentStatus;
  earning: string | null;
  rejectReason: string | null;
  assignedAt: string;
  deliveredAt: string | null;
}

export interface LocationPoint {
  latitude: number;
  longitude: number;
  accuracy?: number;
  heading?: number;
  recordedAt: string;
}

// ----- admin and kitchen -----

export interface Me extends UserAccount {
  /** Kitchen staff only: whether they may accept and reject orders (PRD 4.3). */
  canAcceptRejectOrders: boolean;
}

export interface OrderDelivery {
  assignmentId: string;
  partnerId: string | null;
  partnerName: string | null;
  partnerPhone: string | null;
  status: AssignmentStatus;
  earning: Money | null;
  /** Why the partner declined, or why the delivery was cancelled or failed. */
  reason: string | null;
  assignedAt: string;
  deliveredAt: string | null;
}

/** Kitchen staff receive no customer, address, payment, total, history or delivery details. */
export interface StaffOrder {
  id: string;
  orderNumber: string;
  status: OrderStatus;
  instructions: string | null;
  reason: string | null;
  placedAt: string;
  items: { foodItemId: string; name: string; quantity: number; unitPrice: Money; lineTotal: Money; addons: { name: string; price: Money }[] }[];
  customer: { id: string; name: string; phone: string } | null;
  address: Omit<Address, 'id' | 'isDefault' | 'deliverable'> | null;
  paymentMethod: PaymentMethod | null;
  total: Money | null;
  history: { status: OrderStatus; reason: string | null; at: string }[] | null;
  payment: Payment | null;
  delivery: OrderDelivery | null;
}

export interface Dashboard {
  totalOrders: number;
  todayOrders: number;
  pendingOrders: number;
  acceptedOrders: number;
  preparingOrders: number;
  completedOrders: number;
  cancelledOrders: number;
  rejectedOrders: number;
  totalSales: Money;
  todaySales: Money;
  onlinePaid: Money;
  cashCollected: Money;
  delivery: { waitingForPartner: number; assigned: number; pickedUp: number; onTheWay: number; partnersOnline: number };
}

export interface CategoryInput {
  name: string;
  imageUrl?: string;
  active: boolean;
  sortOrder?: number;
}

export interface FoodItemInput {
  categoryId: string;
  name: string;
  description?: string;
  price: string;
  imageUrl?: string;
  veg: boolean;
  available: boolean;
  preparationTimeMin: number;
  featured: boolean;
  addonIds: string[];
}

export interface Customer {
  id: string;
  name: string;
  phone: string;
  phoneVerified: boolean;
  email: string | null;
  emailVerified: boolean;
  active: boolean;
}

export interface CustomerWithOrders {
  customer: Customer;
  orders: Page<OrderSummary>;
}

export interface NewPartner {
  name: string;
  phone: string;
  email?: string;
  vehicleType: string;
  vehicleNumber?: string;
}

export interface Assignment {
  id: string;
  orderId: string;
  orderNumber: string;
  partnerId: string;
  status: AssignmentStatus;
  earning: Money | null;
  rejectReason: string | null;
  assignedAt: string;
  acceptedAt: string | null;
  pickedUpAt: string | null;
  deliveredAt: string | null;
}

export interface CouponInput {
  code: string;
  discountType: 'PERCENTAGE' | 'FLAT';
  discountValue: string;
  minOrderAmount?: string;
  maxDiscount?: string;
  startDate: string;
  expiryDate: string;
  maxUsage?: number;
  perCustomerLimit?: number;
  active: boolean;
}

export interface Coupon {
  id: string;
  code: string;
  discountType: 'PERCENTAGE' | 'FLAT';
  discountValue: Money;
  minOrderAmount: Money | null;
  maxDiscount: Money | null;
  startDate: string;
  expiryDate: string;
  maxUsage: number | null;
  perCustomerLimit: number | null;
  active: boolean;
  timesUsed: number;
}

export interface AdminPayment extends Payment {
  orderNumber: string | null;
  customer: { name: string; phone: string | null } | null;
}

export interface Refund {
  id: string;
  paymentId: string;
  amount: Money;
  status: string;
  reason: string | null;
  createdAt: string;
}

/** Indian calendar days as yyyy-mm-dd, both inclusive. */
export interface Period {
  from?: string;
  to?: string;
}

export interface SalesReport {
  from: string;
  to: string;
  groupBy: 'day' | 'week' | 'month';
  orders: number;
  sales: Money;
  rows: { starting: string; orders: number; sales: Money; subtotal: Money; discount: Money; tax: Money; deliveryFee: Money }[];
}

export interface PopularItem {
  foodItemId: string;
  name: string;
  portions: number;
  revenue: Money;
}

export interface OrderReport {
  from: string;
  to: string;
  orders: number;
  delivered: number;
  cancelledOrRejected: number;
  cancellationRatePercent: number;
  byStatus: Record<string, number>;
  byDay: { day: string; orders: number }[];
}

export interface PaymentReport {
  from: string;
  to: string;
  methods: { method: string; payments: number; collected: Money; notYetCollected: Money; awaitingReconciliation: Money }[];
  refunded: Money;
}

export interface PartnerReport {
  partnerId: string;
  name: string;
  offered: number;
  delivered: number;
  declined: number;
  failed: number;
  cancelled: number;
  averageMinutesFromPickup: number | null;
  earnings: Money;
}

/** Sent back by the server as a number; sent to it as typed text, so nothing is rounded on the way. */
export type Decimal = number | string;

export interface KitchenSettings {
  openingTime: string;
  closingTime: string;
  temporarilyClosed: boolean;
  kitchenLatitude: Decimal;
  kitchenLongitude: Decimal;
  serviceRadiusKm: Decimal;
  minOrderValue: Decimal;
  avgPrepTimeMin: number;
  deliveryCharge: Decimal;
  freeDeliveryThreshold: Decimal | null;
  taxRate: Decimal;
  supportPhone: string | null;
  supportEmail: string | null;
}

export interface StaffMember {
  id: string;
  name: string;
  phone: string;
  email: string;
  active: boolean;
  canAcceptRejectOrders: boolean;
}

export interface NewStaff {
  name: string;
  phone: string;
  email: string;
  password: string;
  canAcceptRejectOrders: boolean;
}
