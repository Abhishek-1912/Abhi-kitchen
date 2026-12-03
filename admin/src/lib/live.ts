import { createTrackingClient, KITCHEN_ORDERS_TOPIC } from '@abhikitchen/realtime';
import { useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { API_URL, session } from './api';

/** Reads orders again as soon as one changes. Screens also poll, so a lost connection only makes them slower. */
export function useLiveOrders(): boolean {
  const queries = useQueryClient();
  const [live, setLive] = useState(false);
  useEffect(() => {
    const client = createTrackingClient(API_URL, session.getAccessToken);
    const refresh = () => void queries.invalidateQueries({ queryKey: ['admin'] });
    client.onConnect = () => {
      setLive(true);
      client.subscribe(KITCHEN_ORDERS_TOPIC, refresh);
      refresh();
    };
    // A refused connection usually means the access token has expired; the next attempt reads the new one.
    client.onStompError = () => void session.refresh().catch(() => {});
    client.onWebSocketClose = () => setLive(false);
    client.activate();
    return () => void client.deactivate();
  }, [queries]);
  return live;
}
