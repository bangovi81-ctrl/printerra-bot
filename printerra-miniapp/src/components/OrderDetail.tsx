import {useEffect,useState} from "react";
import type {Edit, Order, Pickup, Status, User} from "../api/types";
import {modeNames,pickupNames,statusNames} from "../api/types";
import {changeStatus,deleteOrder,editOrder,errorMessage} from "../api/client";
import {Badge,dateText} from "./OrderCard";
import Icon from "./Icon";
import OrderAttachment from "./OrderAttachment";
import ProductFields from "./ProductFields";
import FilePrintFields from "./FilePrintFields";
import {printDraft,printRequest,changePrint,rulesChanged,type PrintDraft} from "../api/filePrint";
import PaymentField,{PaymentBadge} from "./PaymentField";
import {productDraft,productMetadata,paymentDraft,categoryNames,productLabel,type ProductDraft} from "../api/productCatalog";
import {useI18n} from "../i18n/LanguageProvider";
export default function OrderDetail({token,user,order,onBack,onUpdate,onDeleted,onFailure,onDirty,onBusy}:{token:string;user:User;order:Order;onBack:()=>void;onUpdate:(order:Order)=>void;onDeleted:()=>void;onFailure:(e:unknown)=>boolean;onDirty:(value:boolean)=>void;onBusy:(value:boolean)=>void}) {
  const {t,language,error:localizedError}=useI18n();
  const [editing,setEditing]=useState(false),[phone,setPhone]=useState(order.phone),[pickup,setPickup]=useState(order.pickupPoint),[description,setDescription]=useState(order.description);
  const [product,setProduct]=useState(()=>productDraft(order)),[payment,setPayment]=useState(()=>paymentDraft(order.paymentStatus));
  const [fileDrafts,setFileDrafts]=useState(()=>order.files.map(printDraft)),[fileDetailsDirty,setFileDetailsDirty]=useState(false);
  const [busy,setBusy]=useState(false),[err,setErr]=useState(""),[confirmDelete,setConfirmDelete]=useState(false);
  useEffect(()=>{onDirty(editing);return ()=>onDirty(false);},[editing,onDirty]);
  useEffect(()=>{onBusy(busy);return ()=>onBusy(false);},[busy,onBusy]);
  const executor=user.role==="ADMIN"||(user.role==="EXECUTOR"&&user.telegramId===order.executorTelegramId);
  const editor=executor||user.telegramId===order.creatorTelegramId;
  async function run(task:()=>Promise<void>) {
    if(busy)return;setBusy(true);setErr("");
    try{await task();}catch(e){if(!onFailure(e))setErr(errorMessage(e));}finally{setBusy(false);}
  }
  return <div className="screen">
    <button className="text-button back-link" disabled={busy} onClick={()=>{if(!editing||window.confirm(t("Выйти без сохранения изменений?")))onBack();}}><Icon name="back"/>{t("Назад")}</button>
    <div className="section-row"><h1>{t("Заказ № {id}",{id:order.orderId})}</h1><Badge status={order.status}/></div>
    <section className="panel stack">
      <div className="section-row"><h2>{t("Данные заказа")}</h2>{editor&&!editing&&<button className="text-button" onClick={()=>{setPhone(order.phone);setPickup(order.pickupPoint);setDescription(order.description);setProduct(productDraft(order));setPayment(paymentDraft(order.paymentStatus));setFileDrafts(order.files.map(printDraft));setFileDetailsDirty(false);setErr("");setEditing(true);}}><Icon name="edit"/>{t("Изменить")}</button>}</div>
      {editing?<><ProductFields value={product} onChange={(next:ProductDraft)=>{
        if(rulesChanged(product,next)){setFileDrafts(old=>old.map(f=>changePrint(f,product,next)));setFileDetailsDirty(true);}
        setProduct(next);
      }} disabled={busy}/>
        <PaymentField value={payment} onChange={setPayment} disabled={busy}/>
        <label>{t("Номер телефона")}<input type="tel" value={phone} onChange={e=>setPhone(e.target.value)}/></label>
        <label>{t("Пункт выдачи")}<select value={pickup} onChange={e=>setPickup(e.target.value as Pickup)}>{(Object.keys(pickupNames) as Pickup[]).map(p=><option key={p} value={p}>{t(pickupNames[p])}</option>)}</select></label>
        <label>{t("Описание")}<textarea value={description} maxLength={4000} rows={4} onChange={e=>setDescription(e.target.value)}/></label>
        {product.category&&product.productType&&order.files.length>0&&<div className="stack">
          <h2>{t("Параметры изображений")}</h2>
          {order.files.map((file,i)=><div key={file.fileId} className="stack edit-file-parameters">
            <strong>{file.originalName}</strong>
            <FilePrintFields value={fileDrafts[i]} product={product} mode={order.uploadMode} disabled={busy} onChange={(patch:Partial<PrintDraft>)=>{
              setFileDrafts(old=>old.map((d,n)=>n===i?{...d,...patch}:d));setFileDetailsDirty(true);setErr("");
            }}/>
          </div>)}
        </div>}
        <div className="form-actions"><button className="secondary" disabled={busy} onClick={()=>{setEditing(false);setPhone(order.phone);setPickup(order.pickupPoint);setDescription(order.description);setProduct(productDraft(order));setPayment(paymentDraft(order.paymentStatus));setFileDrafts(order.files.map(printDraft));setFileDetailsDirty(false);setErr("");}}>{t("Отмена")}</button><button className="primary" disabled={busy} onClick={()=>run(async()=>{if(!/^\+?\d{7,15}$/.test(phone.replace(/[ ()-]/g,""))||!description.trim())throw Error("Проверьте телефон и описание.");const changes:Edit={phone,pickupPoint:pickup,description};
          const originalProduct=productDraft(order);
          if(product.category!==originalProduct.category||product.productType!==originalProduct.productType||product.productName!==originalProduct.productName)
            Object.assign(changes,productMetadata(product));
          if(fileDetailsDirty||rulesChanged(originalProduct,product)){
            productMetadata(product);
            changes.sizes=fileDrafts.map(f=>printRequest(f,product,order.uploadMode));
          }
          if(payment&&payment!==order.paymentStatus)changes.paymentStatus=payment;
          const updated=await editOrder(token,order.orderId,changes);onUpdate(updated);setEditing(false);})}>{t("Сохранить")}</button></div>
      </>:<dl className="facts"><dt>{t("Категория")}</dt><dd>{t(categoryNames[order.category??"UNSPECIFIED"])}</dd>
        <dt>{t("Тип товара")}</dt><dd>{t(productLabel(order.productType))}</dd>
        <dt>{t("Товар")}</dt><dd>{order.productName||t("Не указано")}</dd>
        <dt>{t("Статус оплаты")}</dt><dd><PaymentBadge status={order.paymentStatus}/></dd><dt>{t("Телефон")}</dt><dd>{order.phone}</dd><dt>{t("Пункт выдачи")}</dt><dd>{t(pickupNames[order.pickupPoint])}</dd><dt>{t("Описание")}</dt><dd>{order.description}</dd><dt>{t("Тип")}</dt><dd>{t(modeNames[order.uploadMode])}</dd><dt>{t("Создан")}</dt><dd>{dateText(order.createdAt,language)}</dd></dl>}
    </section>
    <section className="panel stack"><div className="section-row"><h2>{t("Файлы")}</h2><span className="muted">{order.fileCount}</span></div>
      {order.files.map(f=><OrderAttachment key={f.fileId} token={token} orderId={order.orderId} file={f} disabled={busy} onFailure={onFailure}/>)}
    </section>
    {executor&&<section className="panel stack"><h2>{t("Статус заказа")}</h2><div className="status-actions">{(Object.keys(statusNames) as Status[]).map(s=><button key={s} className={"pill "+(s===order.status?"selected":"")} disabled={busy||s===order.status} onClick={()=>run(async()=>onUpdate(await changeStatus(token,order.orderId,s)))}>{t(statusNames[s])}</button>)}</div><p className="muted">{t("При закрытии создатель получит уведомление.")}</p></section>}
    {editor&&<section className="panel stack">{!confirmDelete?<button className="danger-link" disabled={busy} onClick={()=>setConfirmDelete(true)}><Icon name="trash"/>{t("Удалить заказ")}</button>:<><h2>{t("Удалить заказ № {id}?",{id:order.orderId})}</h2><p>{t("Заказ и его файлы будут удалены. Отменить это действие нельзя.")}</p><div className="form-actions"><button disabled={busy} className="secondary" onClick={()=>setConfirmDelete(false)}>{t("Отмена")}</button><button disabled={busy} className="danger" onClick={()=>run(async()=>{await deleteOrder(token,order.orderId);onDeleted();})}>{t("Удалить")}</button></div></>}</section>}
    {err&&<p className="error" role="alert">{localizedError(err)}</p>}
  </div>;
}
