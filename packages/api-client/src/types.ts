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
