import { Client } from '@stomp/stompjs';

export const orderTrackingTopic = (orderId: string) => `/topic/orders/${encodeURIComponent(orderId)}/tracking`;
export const KITCHEN_ORDERS_TOPIC = '/topic/kitchen/orders';

export const webSocketUrl = (apiBaseUrl: string) => `${apiBaseUrl.replace(/\/+$/, '').replace(/^http/, 'ws')}/ws`;

/** STOMP client for order tracking and the kitchen board. The connection is for listening only. */
export function createTrackingClient(apiBaseUrl: string, accessToken: string): Client {
  return new Client({
    brokerURL: webSocketUrl(apiBaseUrl),
    connectHeaders: { Authorization: `Bearer ${accessToken}` },
    reconnectDelay: 5000,
  });
}
