import { useEffect, useState } from "react";
import type { Create, Format, Mode, Order, Pickup, Size } from "../api/types";
import { modeNames, pickupNames } from "../api/types";
import { createOrder, errorMessage } from "../api/client";
import Icon from "./Icon";
import ProductFields from "./ProductFields";
import PaymentField from "./PaymentField";
import {emptyProduct,productMetadata,categoryNames,productLabel,paymentNames,type PaymentChoice} from "../api/productCatalog";
import {useI18n} from "../i18n/LanguageProvider";
type FileSlot = { file: File | null; format: Format | ""; width: string; height: string };
const emptySlot = ():FileSlot => ({file:null,format:"",width:"",height:""});
const formats: Format[] = ["A3","A4","A5","A6","CUSTOM"];
const maxFileBytes=20_000_000, maxTotalBytes=200_000_000, maxFiles=50;
export default function CreateForm({token,onCreated,onDirty,onBusy,onFailure}:{token:string;onCreated:(o:Order)=>void;onDirty:(v:boolean)=>void;onBusy:(v:boolean)=>void;onFailure:(e:unknown)=>boolean}) {
  const {t,error:localizedError,bytes}=useI18n();
  const [step,setStep]=useState(0), [id,setId]=useState(""), [mode,setMode]=useState<Mode>("SINGLE_IMAGE");
  const [count,setCount]=useState("2"), [slots,setSlots]=useState<FileSlot[]>([emptySlot()]);
  const [product,setProduct]=useState(emptyProduct),[payment,setPayment]=useState<PaymentChoice|"">("");
  const [phone,setPhone]=useState(""), [pickup,setPickup]=useState<Pickup>("IZMAIL"), [description,setDescription]=useState("");
  const [error,setError]=useState(""), [busy,setBusy]=useState(false);
  const countNum=mode==="MULTIPLE_IMAGES"?Number(count):1;
  useEffect(()=>{window.scrollTo({top:0,behavior:"instant"});},[step]);
  useEffect(()=>onDirty(Boolean(id||phone||description||slots.some(s=>s.file))),[id,phone,description,slots,onDirty]);
  function patch(i:number, value:Partial<FileSlot>) {setSlots(old=>old.map((s,n)=>n===i?{...s,...value}:s)); setError("");}
  function validateFiles():boolean {
    if(slots.length!==countNum||slots.some(s=>!s.file||s.file.size<=0||s.file.size>maxFileBytes)){setError("Прикрепите каждый файл (до 20 МБ на файл).");return false;}
    if(slots.reduce((sum,s)=>sum+(s.file?.size||0),0)>maxTotalBytes){setError("Общий размер файлов — не более 200 МБ.");return false;}
    if(mode!=="OTHER"&&slots.some(s=>!s.format||s.format==="CUSTOM"&&(!/^\d+$/.test(s.width)||!/^\d+$/.test(s.height)||Number(s.width)<1||Number(s.height)<1||Number(s.width)>1_000_000||Number(s.height)>1_000_000))){setError("Укажите корректный размер для каждого файла.");return false;}
    return true;
  }
  function next() {
    setError("");
    if(step===0){
      if(!/^[1-9]\d{4}$/.test(id)){setError("ID заказа должен состоять из пяти цифр.");return;}
      if(mode==="MULTIPLE_IMAGES"&&(!/^\d+$/.test(count)||countNum<2||countNum>maxFiles)){setError("Укажите целое число файлов от 2 до 50.");return;}
      setSlots(old=>Array.from({length:countNum},(_,i)=>old[i]||emptySlot()));
    } else if(step===1 && !validateFiles()) return;
    else if(step===2) {
      try{productMetadata(product);}catch(e){setError(errorMessage(e));return;}
    }
    else if(step===3) {
      if(!payment){setError("Выберите статус оплаты");return;}
      const p=phone.replace(/[ ()-]/g,"");
      if(!/^\+?\d{7,15}$/.test(p)||!description.trim()||[...description.trim()].length>4000){setError("Укажите корректный телефон и описание (до 4000 символов).");return;}
    }
    setStep(s=>s+1);
  }
  async function submit(){
    if(busy||!validateFiles())return;
    const sizes:Size[]=mode==="OTHER"?[]:slots.map(s=>s.format==="CUSTOM"?{format:s.format,widthMm:Number(s.width),heightMm:Number(s.height)}:{format:s.format as Format});
    if(!payment){setError("Выберите статус оплаты");return;}
    let metadata:Create;
    try{metadata={orderId:Number(id),phone,pickupPoint:pickup,description:description.trim(),uploadMode:mode,fileCount:countNum,sizes,
      ...productMetadata(product),paymentStatus:payment};}
    catch(e){setError(errorMessage(e));return;}
    setBusy(true);onBusy(true);setError("");
    try { const o=await createOrder(token,metadata,slots.map(s=>s.file!));onDirty(false);onCreated(o); }
    catch(e){if(!onFailure(e))setError(errorMessage(e));} finally{setBusy(false);onBusy(false);}
  }
  return <div className="screen">
    <h1>{t("Новый заказ")}</h1>
    <div className="steps" aria-label={t("Шаг {current} из {total}",{current:step+1,total:5})}>{["Заказ","Файлы","Категория","Контакты","Проверка"].map((label,i)=><div className={i<=step?"step active":"step"} key={label}><span>{i<step?<Icon name="check"/>:i+1}</span><small>{t(label)}</small></div>)}</div>
    {step===0&&<section className="panel stack">
      <h2>{t("Данные заказа")}</h2>
      <label>{t("ID заказа")}<input value={id} onChange={e=>setId(e.target.value)} inputMode="numeric" maxLength={5} placeholder="12345"/></label>
      <fieldset><legend>{t("Что печатаем?")}</legend>{(Object.keys(modeNames) as Mode[]).map(m=><label className={"choice "+(mode===m?"chosen":"")} key={m}><input type="radio" name="mode" checked={mode===m} onChange={()=>{setMode(m);setSlots([emptySlot()]);}}/><span><strong>{t(modeNames[m])}</strong><small>{t(m==="SINGLE_IMAGE"?"Один файл и размер":m==="MULTIPLE_IMAGES"?"Размер для каждого файла":"Один файл без указания размера")}</small></span></label>)}</fieldset>
      {mode==="MULTIPLE_IMAGES"&&<label>{t("Количество файлов")}<input type="number" min={2} max={maxFiles} step={1} value={count} onChange={e=>setCount(e.target.value)}/></label>}
    </section>}
    {step===1&&<section className="stack">
      <div className="inline-info"><Icon name="upload"/><span>{t("Загрузите по одному файлу в каждое поле. Любой формат, до 20 МБ на файл.")}</span></div>
      {slots.map((s,i)=><div key={i} className="panel stack">
        <div className="section-row"><h2>{t("Файл {current} из {total}",{current:i+1,total:slots.length})}</h2>{s.file&&<span className="success-text"><Icon name="check"/> {t("Загружен")}</span>}</div>
        <label className="file-picker"><Icon name={s.file?"file":"upload"}/><span><strong>{s.file?s.file.name:t("Выбрать файл")}</strong><small>{s.file?bytes(s.file.size):t("PNG, PDF, PSD, JPEG и другие")}</small></span><input type="file" onChange={e=>{const file=e.target.files?.[0];if(file)patch(i,{file});e.target.value="";}}/></label>
        {s.file&&<button className="text-button" onClick={()=>patch(i,{file:null})}>{t("Убрать файл")}</button>}
        {mode!=="OTHER"&&<fieldset><legend>{t("Размер печати")}</legend><div className="size-options">{formats.map(f=><button type="button" className={"pill "+(s.format===f?"selected":"")} key={f} onClick={()=>patch(i,{format:f})}>{f==="CUSTOM"?t("Свой"):f}</button>)}</div>
          {s.format==="CUSTOM"&&<div className="two-col"><label>{t("Ширина, мм")}<input inputMode="numeric" value={s.width} onChange={e=>patch(i,{width:e.target.value})} placeholder="210"/></label><label>{t("Длина, мм")}<input inputMode="numeric" value={s.height} onChange={e=>patch(i,{height:e.target.value})} placeholder="297"/></label></div>}
        </fieldset>}
      </div>)}
    </section>}
    {step===2&&<section className="panel stack">
      <h2>{t("Категория заказа")}</h2>
      <ProductFields value={product} onChange={next=>{setProduct(next);setError("");}}/>
    </section>}
    {step===3&&<section className="panel stack">
      <h2>{t("Контакт и выдача")}</h2>
      <label>{t("Номер телефона")}<input type="tel" value={phone} onChange={e=>setPhone(e.target.value)} placeholder="+373..."/></label>
      <fieldset><legend>{t("Пункт выдачи")}</legend>{(Object.keys(pickupNames) as Pickup[]).map(p=><label key={p} className={"choice "+(pickup===p?"chosen":"")}><input type="radio" name="pickup" checked={pickup===p} onChange={()=>setPickup(p)}/><span>{t(pickupNames[p])}</span></label>)}</fieldset>
      <PaymentField value={payment} onChange={next=>{setPayment(next);setError("");}}/>
      <label>{t("Описание")}<textarea rows={4} maxLength={4000} value={description} onChange={e=>setDescription(e.target.value)} placeholder={t("Цвет ткани, расположение принта, тираж…")}/></label>
    </section>}
    {step===4&&<section className="panel stack"><h2>{t("Проверьте заказ № {id}",{id})}</h2>
      <dl className="facts"><dt>{t("Категория")}</dt><dd>{t(categoryNames[product.category||"UNSPECIFIED"])}</dd>
        <dt>{t("Тип товара")}</dt><dd>{t(productLabel(product.productType||"UNSPECIFIED"))}</dd>
        <dt>{t("Товар")}</dt><dd>{product.productName.trim()}</dd>
        <dt>{t("Статус оплаты")}</dt><dd>{t(paymentNames[payment||"UNSPECIFIED"])}</dd><dt>{t("Режим")}</dt><dd>{t(modeNames[mode])}</dd><dt>{t("Телефон")}</dt><dd>{phone}</dd><dt>{t("Выдача")}</dt><dd>{t(pickupNames[pickup])}</dd><dt>{t("Описание")}</dt><dd>{description}</dd></dl>
      <div className="files-list">{slots.map((s,i)=><div className="summary-file" key={i}><Icon name="file"/><div><strong>{s.file?.name}</strong><small>{mode==="OTHER"?t("Без размера"):s.format==="CUSTOM"?s.width+" × "+s.height+" "+t("мм"):s.format}</small></div></div>)}</div>
      <p className="muted">{t("После создания исполнитель или администратор получит уведомление в Telegram.")}</p></section>}
    {error&&<p className="error" role="alert">{localizedError(error)}</p>}
    <div className="form-actions">{step>0&&<button className="secondary" disabled={busy} onClick={()=>{setStep(step-1);setError("");}}><Icon name="back"/>{t("Назад")}</button>}
      {step<4?<button className="primary" onClick={next}>{t("Продолжить")}<Icon name="next"/></button>:<button className="primary" disabled={busy} onClick={submit}>{t(busy?"Отправка…":"Создать заказ")}<Icon name="check"/></button>}</div>
  </div>
}
