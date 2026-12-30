import {useRef,useState} from "react";
import type {OrderFile} from "../api/types";
import {errorMessage} from "../api/client";
import {openPreparedDownload,prepareDownload,requestNativeDownload,saveInBrowser,type PreparedDownload} from "../api/fileHandling";
import ImagePreview from "./ImagePreview";
import Icon from "./Icon";
import {actualPosition,mugPositions} from "../api/filePrint";
import {telegram} from "../telegram";
import {useI18n} from "../i18n/LanguageProvider";

export default function OrderAttachment({token,orderId,file,disabled,onFailure}:{token:string;orderId:number;file:OrderFile;disabled:boolean;onFailure:(e:unknown)=>boolean}) {
  const {t,error:localizedError,bytes,size}=useI18n();
  const [busy,setBusy]=useState(false),[message,setMessage]=useState(""),[error,setError]=useState("");
  const [prepared,setPrepared]=useState<PreparedDownload|null>(null);
  const generation=useRef(0);
  async function download(){
    if(busy||disabled)return;
    const attempt=++generation.current;
    setBusy(true);setMessage("");setError("");setPrepared(null);
    try {
      const result=await saveInBrowser(token,orderId,file);
      if(result==="saved"){setMessage("Файл сохранён.");return;}
      if(result==="cancelled")return;
      const ticket=await prepareDownload(token,orderId,file);
      setPrepared(ticket);
      setMessage("Подтвердите скачивание в Telegram.");
      const native=requestNativeDownload(ticket,file.originalName,accepted=>{
        if(generation.current!==attempt)return;
        setMessage(accepted?"Запрос на скачивание принят Telegram.":"Скачивание отменено.");
      });
      if(!native) {
        if(!telegram?.initData) {
          openPreparedDownload(ticket,file.originalName);
          setMessage("Скачивание передано браузеру.");
        } else {
          setMessage("Нажмите «Сохранить через браузер», чтобы скачать файл.");
        }
      }
    }catch(e){if(!onFailure(e))setError(errorMessage(e));}finally{setBusy(false);}
  }
  function openBrowser(){
    if(!prepared)return;
    setError("");
    try {
      openPreparedDownload(prepared,file.originalName);
      setMessage("Скачивание передано браузеру.");
    }catch(e){setError(errorMessage(e));}
  }
  return <div className="order-attachment">
    <ImagePreview token={token} orderId={orderId} file={file}/>
    <div className="file-row">
      <div className="file-icon"><Icon name="file"/></div>
      <div className="file-info"><strong>{file.originalName}</strong><small>{size(file.size)} · {bytes(file.sizeBytes,true)}</small></div>
      <button className="icon-button" aria-label={t("Скачать {name}",{name:file.originalName})} title={t("Скачать файл")} disabled={busy||disabled} onClick={download}><Icon name="download"/></button>
    </div>
    {actualPosition(file.mugPosition)&&<p className="muted">{t("Позиция на кружке")}: {t(mugPositions[file.mugPosition])}</p>}
    {file.comment?.trim()&&<p className="file-comment"><strong>{t("Комментарий")}:</strong> {file.comment}</p>}
    {busy&&<p className="muted" role="status">{t("Подготавливаем файл…")}</p>}
    {message&&<p className="muted" role="status">{t(message)}</p>}
    {prepared&&<button className="secondary download-fallback" disabled={busy||disabled} onClick={openBrowser}>{t("Сохранить через браузер")}</button>}
    {error&&<p className="error" role="alert">{localizedError(error)}</p>}
  </div>;
}
