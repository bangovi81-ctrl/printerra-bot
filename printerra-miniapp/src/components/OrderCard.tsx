import type { Order, Status } from "../api/types";
import { pickupNames, statusNames } from "../api/types";
import Icon from "./Icon";
import {categoryNames,productLabel} from "../api/productCatalog";
import {PaymentBadge} from "./PaymentField";
import {useI18n} from "../i18n/LanguageProvider";
import {intlLocale,type Language} from "../i18n/locale";
export function Badge({status}:{status:Status}) { const {t}=useI18n(); return <span className={"badge "+status.toLowerCase()}><span className="dot"/>{t(statusNames[status])}</span>; }
export function dateText(value:string,language:Language) {
  try { return new Intl.DateTimeFormat(intlLocale(language),{day:"numeric",month:"short",hour:"2-digit",minute:"2-digit"}).format(new Date(value)); } catch { return "—"; }
}
export default function OrderCard({order,onOpen}:{order:Order;onOpen:()=>void}) {
  const {language,t,size}=useI18n();
  return <button className="order-card" onClick={onOpen} aria-label={t("Открыть заказ {id}",{id:order.orderId})}>
    <div className="card-head"><strong>№ {order.orderId}</strong><Badge status={order.status}/></div>
    <div className="card-product"><span>{t(categoryNames[order.category??"UNSPECIFIED"])} · {t(productLabel(order.productType))}</span><PaymentBadge status={order.paymentStatus}/></div>
    {order.productName&&<strong className="product-name">{order.productName}</strong>}
    <p className="order-description">{order.description}</p>
    <div className="card-meta"><span><Icon name="phone"/>{order.phone}</span><span><Icon name="pin"/>{t(pickupNames[order.pickupPoint])}</span></div>
    <div className="card-foot"><span><Icon name="file"/>{order.fileCount} · {order.files.map(f=>size(f.size)).join(", ")}</span><Icon name="next"/></div>
    <small>{dateText(order.createdAt,language)}</small>
  </button>;
}
