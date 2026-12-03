import { dateTime, type StaffOrder } from '@abhikitchen/api-client';
import { Link } from 'react-router';
import { Table } from '../../components/ui';
import { OrderActions } from './OrderActions';
import { DeliveryCell, itemLine, PaymentCell, StatusBadge } from './OrderParts';

export function OrderTable({ orders }: { orders: StaffOrder[] }) {
  return (
    <Table columns={['Order', 'Customer', 'Items', 'Payment', 'Status', 'Delivery', 'Action']}>
      {orders.map((order) => (
        <tr key={order.id}>
          <td><Link to={`/orders/${order.id}`} className="num">{order.orderNumber}</Link><div className="small muted">{dateTime(order.placedAt)}</div></td>
          <td>{order.customer?.name ?? '—'}<div className="small muted">{order.address?.street}</div></td>
          <td>{order.items.map((item, i) => <div key={i}>{itemLine(item)}</div>)}</td>
          <td><PaymentCell order={order} /></td>
          <td><StatusBadge status={order.status} /></td>
          <td><DeliveryCell order={order} /></td>
          <td><OrderActions order={order} /></td>
        </tr>
      ))}
    </Table>
  );
}
