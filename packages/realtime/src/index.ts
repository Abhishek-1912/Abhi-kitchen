import { Client } from '@stomp/stompjs';
import type { TrackingUpdate } from '@abhikitchen/api-client';

export const orderTrackingTopic = (orderId: string) => `/topic/orders/${encodeURIComponent(orderId)}/tracking`;
export const KITCHEN_ORDERS_TOPIC = '/topic/kitchen/orders';

export const webSocketUrl = (apiBaseUrl: string) => `${apiBaseUrl.replace(/\/+$/, '').replace(/^http/, 'ws')}/ws`;

/**
 * STOMP client for order tracking and the kitchen board. The connection is for listening only.
 * The token is read before every attempt, because the one used last time may have expired.
 */
export function createTrackingClient(apiBaseUrl: string, getAccessToken: () => string | null): Client {
  const client = new Client({
    brokerURL: webSocketUrl(apiBaseUrl),
    reconnectDelay: 5000,
    // React Native's WebSocket drops the trailing NULL of text frames; these two settings work around it.
    forceBinaryWSFrames: true,
    appendMissingNULLonIncoming: true,
  });
  client.beforeConnect = async () => {
    client.connectHeaders = { Authorization: `Bearer ${getAccessToken() ?? ''}` };
  };
  return client;
}

/** The parts of the STOMP client used to watch one order. */
export interface TrackingSocket {
  activate(): void;
  deactivate(): Promise<void>;
  subscribe(destination: string, handler: (message: { body: string }) => void): unknown;
  onConnect?: (...args: any[]) => void;
  onWebSocketClose?: (...args: any[]) => void;
}

export function watchOrder(
  client: TrackingSocket,
  orderId: string,
  handlers: { onUpdate(update: TrackingUpdate): void; onLive(live: boolean): void },
): () => void {
  let stopped = false;
  client.onConnect = () => {
    if (stopped) return;
    handlers.onLive(true);
    client.subscribe(orderTrackingTopic(orderId), (message) => {
      let update: TrackingUpdate;
      try {
        update = JSON.parse(message.body);
      } catch {
        return;
      }
      if (!stopped) handlers.onUpdate(update);
    });
  };
  client.onWebSocketClose = () => {
    if (!stopped) handlers.onLive(false);
  };
  client.activate();
  return () => {
    stopped = true;
    void client.deactivate();
  };
}
