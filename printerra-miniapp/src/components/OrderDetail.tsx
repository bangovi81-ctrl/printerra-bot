import {useState} from "react";
import type {Order, Pickup, Status, User} from "../api/types";
import {modeNames,pickupNames,statusNames} from "../api/types";
import {changeStatus,deleteOrder,downloadFile,editOrder,errorMessage} from "../api/client";
import {Badge,dateText} from "./OrderCard";
import Icon from "./Icon";
export default function OrderDetail({token,user,order,onBack,onUpdate,onDeleted,onFailure}:{token:string;user:User;order:Order;onBack:()=>void;onUpdate:(order:Order)=>void;onDeleted:()=>void;onFailure:(e:unknown)=>boolean}) {
  const [editing,setEditing]=useState(false),[phone,setPhone]=useState(order.phone),[pickup,setPickup]=useState(order.pickupPoint),[description,setDescription]=useState(order.description);
  const [busy,setBusy]=useState(false),[err,setErr]=useState(""),[confirmDelete,setConfirmDelete]=useState(false);
  const executor=user.role==="EXECUTOR"&&user.telegramId===order.executorTelegramId;
  const editor=executor||user.telegramId===order.creatorTelegramId;
  async function run(task:()=>Promise<void>) {
    if(busy)return;setBusy(true);setErr("");
    try{await task();}catch(e){if(!onFailure(e))setErr(errorMessage(e));}finally{setBusy(false);}
  }
  return <div className="screen">
    <button className="text-button back-link" disabled={busy} onClick={()=>{if(!editing||window.confirm("Выйти без сохранения изменений?"))onBack();}}><Icon name="back"/>Назад</button>
    <div className="section-row"><h1>Заказ № {order.orderId}</h1><Badge status={order.status}/></div>
    <section className="panel stack">
      <div className="section-row"><h2>Данные заказа</h2>{editor&&!editing&&<button className="text-button" onClick={()=>setEditing(true)}><Icon name="edit"/>Изменить</button>}</div>
      {editing?<><label>Номер телефона<input type="tel" value={phone} onChange={e=>setPhone(e.target.value)}/></label>
        <label>Пункт выдачи<select value={pickup} onChange={e=>setPickup(e.target.value as Pickup)}>{(Object.keys(pickupNames) as Pickup[]).map(p=><option key={p} value={p}>{pickupNames[p]}</option>)}</select></label>
        <label>Описание<textarea value={description} maxLength={4000} rows={4} onChange={e=>setDescription(e.target.value)}/></label>
        <div className="form-actions"><button className="secondary" disabled={busy} onClick={()=>{setEditing(false);setPhone(order.phone);setPickup(order.pickupPoint);setDescription(order.description);}}>Отмена</button><button className="primary" disabled={busy} onClick={()=>run(async()=>{if(!/^\+?\d{7,15}$/.test(phone.replace(/[ ()-]/g,""))||!description.trim())throw Error("Проверьте телефон и описание.");const updated=await editOrder(token,order.orderId,{phone,pickupPoint:pickup,description});onUpdate(updated);setEditing(false);})}>Сохранить</button></div>
      </>:<dl className="facts"><dt>Телефон</dt><dd>{order.phone}</dd><dt>Пункт выдачи</dt><dd>{pickupNames[order.pickupPoint]}</dd><dt>Описание</dt><dd>{order.description}</dd><dt>Тип</dt><dd>{modeNames[order.uploadMode]}</dd><dt>Создан</dt><dd>{dateText(order.createdAt)}</dd></dl>}
    </section>
    <section className="panel stack"><div className="section-row"><h2>Файлы</h2><span className="muted">{order.fileCount}</span></div>
      {order.files.map(f=><div key={f.fileId} className="file-row"><div className="file-icon"><Icon name="file"/></div><div className="file-info"><strong>{f.originalName}</strong><small>{f.size.displayName} · {(f.sizeBytes/1_000_000).toFixed(2)} МБ</small></div><button className="icon-button" aria-label={"Скачать "+f.originalName} disabled={busy} onClick={()=>run(()=>downloadFile(token,order.orderId,f))}><Icon name="download"/></button></div>)}
    </section>
    {executor&&<section className="panel stack"><h2>Статус заказа</h2><div className="status-actions">{(Object.keys(statusNames) as Status[]).map(s=><button key={s} className={"pill "+(s===order.status?"selected":"")} disabled={busy||s===order.status} onClick={()=>run(async()=>onUpdate(await changeStatus(token,order.orderId,s)))}>{statusNames[s]}</button>)}</div><p className="muted">При закрытии создатель получит уведомление.</p></section>}
    {editor&&<section className="panel stack">{!confirmDelete?<button className="danger-link" disabled={busy} onClick={()=>setConfirmDelete(true)}><Icon name="trash"/>Удалить заказ</button>:<><h2>Удалить заказ № {order.orderId}?</h2><p>Заказ и его файлы будут удалены. Отменить это действие нельзя.</p><div className="form-actions"><button disabled={busy} className="secondary" onClick={()=>setConfirmDelete(false)}>Отмена</button><button disabled={busy} className="danger" onClick={()=>run(async()=>{await deleteOrder(token,order.orderId);onDeleted();})}>Удалить</button></div></>}</section>}
    {err&&<p className="error" role="alert">{err}</p>}
  </div>;
}
