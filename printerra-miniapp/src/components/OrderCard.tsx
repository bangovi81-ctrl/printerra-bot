import type { Order, Status } from "../api/types";
import { pickupNames, statusNames } from "../api/types";
import Icon from "./Icon";
export function Badge({status}:{status:Status}) { return <span className={"badge "+status.toLowerCase()}><span className="dot"/>{statusNames[status]}</span>; }
export function dateText(value:string) {
  try { return new Intl.DateTimeFormat("ru-RU",{day:"numeric",month:"short",hour:"2-digit",minute:"2-digit"}).format(new Date(value)); } catch { return "—"; }
}
export default function OrderCard({order,onOpen}:{order:Order;onOpen:()=>void}) {
  return <button className="order-card" onClick={onOpen} aria-label={"Открыть заказ "+order.orderId}>
    <div className="card-head"><strong>№ {order.orderId}</strong><Badge status={order.status}/></div>
    <p className="order-description">{order.description}</p>
    <div className="card-meta"><span><Icon name="phone"/>{order.phone}</span><span><Icon name="pin"/>{pickupNames[order.pickupPoint]}</span></div>
    <div className="card-foot"><span><Icon name="file"/>{order.fileCount} · {order.files.map(f=>f.size.displayName).join(", ")}</span><Icon name="next"/></div>
    <small>{dateText(order.createdAt)}</small>
  </button>;
}
