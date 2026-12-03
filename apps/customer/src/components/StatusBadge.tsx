import type { OrderStatus } from '@abhikitchen/api-client';
import { Badge } from '@abhikitchen/ui-native';
import { statusLabel, statusTone } from '../lib/orderStatus';

export const StatusBadge = ({ status }: { status: OrderStatus }) => <Badge label={statusLabel(status)} tone={statusTone(status)} />;
