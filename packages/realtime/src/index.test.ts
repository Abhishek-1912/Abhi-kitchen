import { describe, expect, it } from 'vitest';
import { orderTrackingTopic, webSocketUrl } from './index';

describe('realtime addresses', () => {
  it('builds the tracking topic', () => {
    expect(orderTrackingTopic('abc')).toBe('/topic/orders/abc/tracking');
  });
  it('switches the API URL to a WebSocket URL', () => {
    expect(webSocketUrl('http://localhost:8095/')).toBe('ws://localhost:8095/ws');
    expect(webSocketUrl('https://api.example.com')).toBe('wss://api.example.com/ws');
  });
});
