export interface Item {
  id: number;
  name: string;
  quantity: number;
  unitPrice: number;
  length: number;
  availableQuantity: number;
  width: number;
  height: number;
  /** Derived server-side from length x width x height; never sent by the client. */
  packageVolume?: number;
}

export interface OrderItem {
  id: number;
  itemId: number;
  itemName: string;
  requestedQuantity: number;
  deadlineDate?: string | null;
  packageVolume?: number;
}

export interface Order {
  id: number;
  orderNumber: string;
  status: OrderStatus;
  items: OrderItem[];
  clientUsername?: string;
  createdDate?: string;
  submittedDate?: string;
  declineReason?: string;
  itemCount?: number;
}

export interface DeliverySchedulingInfo {
  availableDates: string[];
  requiredVolume: number;
  clientDeadline?: string | null;
  earliestDeliveryDate: string;
  latestDeliveryDate: string;
  schedulingWindowDays: number;
  totalFleetCapacity: number;
  registeredTrucks: number;
  blockingReasons: string[];
}

export interface OrderSummary {
  id: number;
  orderNumber: string;
  status: OrderStatus;
  createdDate?: string;
  submittedDate?: string;
  clientUsername?: string;
  itemCount?: number;
}

export interface Truck {
  id: number;
  chassisNumber: string;
  licensePlate: string;
  containerVolume: number;
}

export interface User {
  id: number;
  username: string;
  email: string;
  role: UserRole;
  enabled: boolean;
}

export interface DeliverySchedule {
  orderId: number;
  date: string;
  truckIds: number[];
}

export enum OrderStatus {
  CREATED = 'CREATED',
  AWAITING_APPROVAL = 'AWAITING_APPROVAL',
  APPROVED = 'APPROVED',
  DECLINED = 'DECLINED',
  UNDER_DELIVERY = 'UNDER_DELIVERY',
  FULFILLED = 'FULFILLED',
  CANCELED = 'CANCELED'
}

/** Display names for order statuses, shared by the client and manager order screens. */
export const ORDER_STATUS_LABELS: Record<OrderStatus, string> = {
  [OrderStatus.CREATED]: 'Draft',
  [OrderStatus.AWAITING_APPROVAL]: 'Awaiting Review',
  [OrderStatus.APPROVED]: 'Approved',
  [OrderStatus.DECLINED]: 'Declined',
  [OrderStatus.UNDER_DELIVERY]: 'In Delivery',
  [OrderStatus.FULFILLED]: 'Completed',
  [OrderStatus.CANCELED]: 'Canceled'
};

export enum UserRole {
  CLIENT = 'CLIENT',
  WAREHOUSE_MANAGER = 'WAREHOUSE_MANAGER',
  SYSTEM_ADMIN = 'SYSTEM_ADMIN'
}

export interface AuthResponse {
  token: string;
  username: string;
  role: string;
}

export interface CreateOrderItemRequest {
  itemId: number;
  quantity: number;
  deadlineDate: string | null;
}

export interface CreateUserRequest {
  username: string;
  email: string;
  password: string;
  role: UserRole;
}
